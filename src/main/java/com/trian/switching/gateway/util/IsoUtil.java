package com.trian.switching.gateway.util;

import org.jpos.iso.ISODate;
import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOUtil;

import java.util.Date;

public final class IsoUtil {
    private IsoUtil() {}

    public static boolean isResponseMTI(String mti) {
        if (mti == null || mti.length() != 4) return false;
        // Common ISO8583 patterns: xx10 (response), xx30 (advice response), 1814 (echo resp)
        return mti.endsWith("10") || mti.endsWith("30") || mti.endsWith("14");
    }

    public static String toResponseMTI(String mti) {
        if (mti == null || mti.length() != 4) return mti;
        char[] c = mti.toCharArray();
        c[2] = '1'; // 0200->0210, 0800->0810, 1200->1210, 1804->1814
        return new String(c);
        }

    public static String toRequestMTI(String mti) {
        if (mti == null || mti.length() != 4) return mti;
        char[] c = mti.toCharArray();
        c[2] = '0'; // 0210->0200, 0810->0800, 1210->1200, 1814->1804
        return new String(c);
    }

    public static ISOMsg makeResponse(ISOMsg req) throws ISOException {
        ISOMsg resp = (ISOMsg) req.clone();
        // Flip only if original is a request
        if (!isResponseMTI(req.getMTI())) {
            resp.setMTI(toResponseMTI(req.getMTI()));
        }
        // Ensure date/time fields
        if (!resp.hasField(7)) resp.set(7, ISODate.getDateTime(new Date()));
        if (!resp.hasField(12)) resp.set(12, ISODate.getTime(new Date()));
        if (!resp.hasField(13)) resp.set(13, ISODate.getDate(new Date()));
        return resp;
    }
}
