package com.trian.switching.gateway.listener;

import com.trian.switching.gateway.config.SpringContext;
import com.trian.switching.gateway.router.GatewayRouter;
import com.trian.switching.gateway.util.IsoUtil;
import com.trian.switching.gateway.util.PanMasker;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOSource;
import org.jpos.iso.ISOUtil;
import org.jpos.iso.ISORequestListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PosRequestListener implements ISORequestListener {
    private static final Logger log = LoggerFactory.getLogger(PosRequestListener.class);

    @Override
    public boolean process(ISOSource source, ISOMsg m) {
        try {
            String mti = m.getMTI();
            log.info("POS >> {}\n{}", mti, PanMasker.maskDump(m));

            ISOMsg resp;
            switch (mti) {
                case "0800": // Network management - echo / signon
                    resp = IsoUtil.makeResponse(m);
                    resp.set(39, "00");
                    break;
                case "0400": // Reversal - TODO: implement full reversal flow
                    resp = IsoUtil.makeResponse(m);
                    resp.set(39, "00"); // TODO: proper reversal handling
                    break;
                case "0200": // Financial request
                    GatewayRouter router = SpringContext.getBean(GatewayRouter.class);
                    resp = router.routeFromPos(m);
                    break;
                default:
                    resp = IsoUtil.makeResponse(m);
                    resp.set(39, "06"); // Unsupported MTI
                    break;
            }

            // Preserve STAN/RRN already ensured in router; ensure safe defaults here
            if (m.hasField(11) && !resp.hasField(11)) resp.set(11, m.getString(11));
            if (m.hasField(37) && !resp.hasField(37)) resp.set(37, m.getString(37));

            log.info("POS << {} (39={})\n{}", resp.getMTI(), resp.getString(39), PanMasker.maskDump(resp));
            source.send(resp);
            return true;
        } catch (Exception e) {
            try {
                ISOMsg err = IsoUtil.makeResponse(m);
                err.set(39, "96");
                source.send(err);
            } catch (Exception ignore) {}
            log.error("Error processing POS message", e);
            return true;
        }
    }
}

