package com.trian.switching.gateway.util;

import org.jpos.iso.ISOMsg;

public final class PanMasker {
    private PanMasker() {}

    public static String maskPan(String pan) {
        if (pan == null || pan.length() < 10) return "************";
        String lead = pan.substring(0, 6);
        String tail = pan.substring(pan.length() - 4);
        StringBuilder sb = new StringBuilder();
        sb.append(lead);
        for (int i = 0; i < pan.length() - 10; i++) sb.append('X');
        sb.append(tail);
        return sb.toString();
    }

    public static String maskDump(ISOMsg m) {
        try {
            ISOMsg t = (ISOMsg) m.clone();
            if (t.hasField(2)) t.set(2, maskPan(t.getString(2)));
            if (t.hasField(35)) t.set(35, maskTrack2(t.getString(35)));
            return t.toString();
        } catch (Exception e) {
            return m.toString();
        }
    }

    private static String maskTrack2(String track2) {
        if (track2 == null) return null;
        int sep = track2.indexOf('=');
        String pan = sep > 0 ? track2.substring(0, sep) : track2;
        String maskedPan = maskPan(pan);
        return sep > 0 ? maskedPan + track2.substring(sep) : maskedPan;
    }
}

