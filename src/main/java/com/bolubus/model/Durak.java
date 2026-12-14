package com.bolubus.model;

import java.util.List;

public class Durak {

    public record Gelis(String hat, String hatAdi, String yon, int dk, String durum, Integer sonrakiDk) {
    }

    private final int no;
    private final String ad;
    private final String konum;
    private final double lat;
    private final double lng;
    private final List<String> hatlar;
    private final int mesafe;
    private final List<Gelis> gelisler;

    public Durak(int no, String ad, String konum, double lat, double lng,
            List<String> hatlar, int mesafe, List<Gelis> gelisler) {
        this.no = no;
        this.ad = ad;
        this.konum = konum;
        this.lat = lat;
        this.lng = lng;
        this.hatlar = hatlar;
        this.mesafe = mesafe;
        this.gelisler = gelisler;
    }

    public int getNo() {
        return no;
    }

    public String getAd() {
        return ad;
    }

    public String getKonum() {
        return konum;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }

    public List<String> getHatlar() {
        return hatlar;
    }

    public int getMesafe() {
        return mesafe;
    }

    public int getYurumeDk() {
        return Math.max(1, (int) Math.ceil(mesafe / 70.0));
    }

    public List<Gelis> getGelisler() {
        return gelisler;
    }
}