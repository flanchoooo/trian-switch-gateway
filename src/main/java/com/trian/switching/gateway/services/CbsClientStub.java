package com.trian.switching.gateway.services;

import com.trian.switching.gateway.util.IsoUtil;
import org.jpos.iso.ISOMsg;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

@Service
public class CbsClientStub {
    private static final Logger log = LoggerFactory.getLogger(CbsClientStub.class);

    @Value("${cbs.stub.latency.ms:50}")
    private long latencyMs;

    private final Random random = new Random();

    // Simulate CBS authorization/processing
    public ISOMsg authorize(ISOMsg req) throws Exception {
        Thread.sleep(Math.min(latencyMs, 500));
        ISOMsg resp = IsoUtil.makeResponse(req);

        // Field 39: approve most, decline some
        String respCode = random.nextInt(100) < 95 ? "00" : "05";
        resp.set(39, respCode);

        // Field 38: auth code when approved
        if ("00".equals(respCode)) {
            resp.set(38, String.format("%06d", random.nextInt(999999)));
        }

        // Echo back critical fields
        if (req.hasField(11)) resp.set(11, req.getString(11));
        if (req.hasField(37)) resp.set(37, req.getString(37));

        // Ensure RRN exists
        if (!resp.hasField(37)) {
            String rrn = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMddHHmmss"));
            resp.set(37, rrn);
        }

        return resp;
    }
}

