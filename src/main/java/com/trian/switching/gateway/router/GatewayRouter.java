package com.trian.switching.gateway.router;

import com.trian.switching.gateway.services.CbsClientStub;
import com.trian.switching.gateway.services.ZimSwitchClient;
import com.trian.switching.gateway.util.IsoUtil;
import org.jpos.iso.ISOMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
public class GatewayRouter {
    private static final Logger log = LoggerFactory.getLogger(GatewayRouter.class);
    private final ZimSwitchClient zimswitch;
    private final CbsClientStub cbs;
    private final Set<String> issuerBins;

    public GatewayRouter(ZimSwitchClient zimswitch, CbsClientStub cbs,
                         @Value("${issuer.bins:}") String issuerBinsCsv) {
        this.zimswitch = zimswitch;
        this.cbs = cbs;
        this.issuerBins = new HashSet<>();
        if (issuerBinsCsv != null && !issuerBinsCsv.isBlank()) {
            Arrays.stream(issuerBinsCsv.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(this.issuerBins::add);
        }
        log.info("Issuer BINs configured: {}", this.issuerBins);
    }

    public ISOMsg routeFromPos(ISOMsg req) throws Exception {
        String pan = req.hasField(2) ? req.getString(2) : null;
        String bin = (pan != null && pan.length() >= 6) ? pan.substring(0, 6) : "";
        boolean onUs = issuerBins.contains(bin);

        if (onUs) {
            // On-us: forward to CBS
            ISOMsg cbsResp = cbs.authorize(req);
            return finalizeResponse(req, cbsResp);
        } else {
            // Off-us: forward to ZimSwitch via MUX
            ISOMsg zsResp = zimswitch.forward(req);
            return finalizeResponse(req, zsResp);
        }
    }

    public ISOMsg routeFromZimSwitch(ISOMsg req) throws Exception {
        ISOMsg cbsResp = cbs.authorize(req);
        return finalizeResponse(req, cbsResp);
    }

    private ISOMsg finalizeResponse(ISOMsg original, ISOMsg downstreamResp) throws Exception {
        // Ensure it's a proper response to the original request
        ISOMsg resp = IsoUtil.makeResponse(original);
        // Copy downstream response fields
        if (downstreamResp != null) {
            for (int i = 2; i <= 128; i++) {
                if (downstreamResp.hasField(i)) {
                    byte[] b = downstreamResp.getBytes(i);
                    if (b != null) {
                        resp.set(i, b);
                    } else {
                        resp.set(i, downstreamResp.getString(i));
                    }
                }
            }
        }
        // Preserve STAN / RRN
        if (original.hasField(11)) resp.set(11, original.getString(11));
        if (original.hasField(37)) resp.set(37, original.getString(37));
        // Map 39
        if (!resp.hasField(39)) resp.set(39, "96");
        return resp;
    }
}
