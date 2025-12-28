package com.trian.switching.gateway.services;

import jakarta.annotation.PostConstruct;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOUtil;
import org.jpos.iso.MUX;
import org.jpos.util.NameRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.trian.switching.gateway.util.IsoUtil;

@Service
public class ZimSwitchClient {
    private static final Logger log = LoggerFactory.getLogger(ZimSwitchClient.class);

    @Value("${zimswitch.mux.name:mux.zs}")
    private String muxName;

    @Value("${zimswitch.out.timeout.ms:30000}")
    private int timeoutMs;

    private volatile MUX mux;

    @PostConstruct
    public void setup() {
        // Try initial lookup; Q2 might still be starting, so this may fail initially.
        tryLookupMux();
    }

    private void tryLookupMux() {
        try {
            MUX found = (MUX) NameRegistrar.get(muxName);
            this.mux = found;
            log.info("Found outbound MUX '{}' via NameRegistrar", muxName);
        } catch (NameRegistrar.NotFoundException e) {
            log.warn("MUX '{}' not found yet; will retry on first use", muxName);
        }
    }

    public ISOMsg forward(ISOMsg req) throws Exception {
        if (mux == null) {
            tryLookupMux();
            if (mux == null) throw new IllegalStateException("MUX '" + muxName + "' not initialized");
        }
        ISOMsg outbound = (ISOMsg) req.clone();
        // Ensure it's a request MTI
        if (IsoUtil.isResponseMTI(outbound.getMTI())) {
            outbound.setMTI(IsoUtil.toRequestMTI(outbound.getMTI()));
        }
        ISOMsg resp = mux.request(outbound, timeoutMs);
        if (resp == null) {
            ISOMsg timeout = (ISOMsg) outbound.clone();
            timeout.setMTI(IsoUtil.toResponseMTI(outbound.getMTI()));
            timeout.set(39, "91");
            return timeout;
        }
        return resp;
    }
}
