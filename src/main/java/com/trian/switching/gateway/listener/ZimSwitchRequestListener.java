package com.trian.switching.gateway.listener;

import com.trian.switching.gateway.config.SpringContext;
import com.trian.switching.gateway.router.GatewayRouter;
import com.trian.switching.gateway.util.IsoUtil;
import com.trian.switching.gateway.util.PanMasker;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISORequestListener;
import org.jpos.iso.ISOSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZimSwitchRequestListener implements ISORequestListener {
    private static final Logger log = LoggerFactory.getLogger(ZimSwitchRequestListener.class);

    @Override
    public boolean process(ISOSource source, ISOMsg m) {
        try {
            String mti = m.getMTI();
            log.info("ZS >> {}\n{}", mti, PanMasker.maskDump(m));

            ISOMsg resp;
            switch (mti) {
                case "1804": // Echo test
                    resp = IsoUtil.makeResponse(m);
                    resp.set(39, "00");
                    break;
                case "1400": // Reversal advice
                case "1200": // Financial request from switch -> to CBS
                    GatewayRouter router = SpringContext.getBean(GatewayRouter.class);
                    resp = router.routeFromZimSwitch(m);
                    break;
                default:
                    resp = IsoUtil.makeResponse(m);
                    resp.set(39, "06");
            }

            if (m.hasField(11) && !resp.hasField(11)) resp.set(11, m.getString(11));
            if (m.hasField(37) && !resp.hasField(37)) resp.set(37, m.getString(37));

            log.info("ZS << {} (39={})\n{}", resp.getMTI(), resp.getString(39), PanMasker.maskDump(resp));
            source.send(resp);
            return true;
        } catch (Exception e) {
            try {
                ISOMsg err = IsoUtil.makeResponse(m);
                err.set(39, "96");
                source.send(err);
            } catch (Exception ignore) {}
            log.error("Error processing ZimSwitch message", e);
            return true;
        }
    }
}

