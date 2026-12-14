package com.bolubus.model;

import java.util.List;

public record RotaOnerisi(
        String id,
        String hatAdi,
        int sureDk,
        String aktarma,
        double ucret,
        boolean enHizli,
        int sonrakiDk,
        List<Durak> duraklar) {

    public record Durak(
            String ad,
            double lat,
            double lng,
            boolean gecildi,
            Integer dk,
            String otobus,
            Integer otobusDk) {
    }
}
