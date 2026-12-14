package com.bolubus.model;

import java.util.List;

public class Guzergah {
    private String hatKodu;
    private String hatAdi;
    private String kategori;
    private String ozetRota;
    private int seferSikligiDk;
    private String calismaSaatleri;
    private List<String> notlar;
    private List<String> haftaIciSaatler;
    private List<String> haftaSonuSaatler;
    private List<DurakNoktasi> duraklar;

    public static class DurakNoktasi {
        private String ad;
        private double enlem;
        private double boylam;
        private int gidisDakikaFarki;

        public DurakNoktasi(String ad, double enlem, double boylam, int gidisDakikaFarki) {
            this.ad = ad;
            this.enlem = enlem;
            this.boylam = boylam;
            this.gidisDakikaFarki = gidisDakikaFarki;
        }

        public String getAd() {
            return ad;
        }

        public double getEnlem() {
            return enlem;
        }

        public double getBoylam() {
            return boylam;
        }

        public int getGidisDakikaFarki() {
            return gidisDakikaFarki;
        }
    }

    public Guzergah(String hatKodu, String hatAdi, String kategori, String ozetRota,
            int seferSikligiDk, String calismaSaatleri, List<DurakNoktasi> duraklar) {
        this(hatKodu, hatAdi, kategori, ozetRota, seferSikligiDk, calismaSaatleri,
                List.of(), List.of(), List.of(), duraklar);
    }

    public Guzergah(String hatKodu, String hatAdi, String kategori, String ozetRota,
            int seferSikligiDk, String calismaSaatleri,
            List<String> notlar, List<String> haftaIciSaatler, List<String> haftaSonuSaatler,
            List<DurakNoktasi> duraklar) {
        this.hatKodu = hatKodu;
        this.hatAdi = hatAdi;
        this.kategori = kategori;
        this.ozetRota = ozetRota;
        this.seferSikligiDk = seferSikligiDk;
        this.calismaSaatleri = calismaSaatleri;
        this.notlar = notlar;
        this.haftaIciSaatler = haftaIciSaatler;
        this.haftaSonuSaatler = haftaSonuSaatler;
        this.duraklar = duraklar;
    }

    public String getHatKodu() {
        return hatKodu;
    }

    public String getHatAdi() {
        return hatAdi;
    }

    public String getKategori() {
        return kategori;
    }

    public String getOzetRota() {
        return ozetRota;
    }

    public int getSeferSikligiDk() {
        return seferSikligiDk;
    }

    public String getCalismaSaatleri() {
        return calismaSaatleri;
    }

    public List<String> getNotlar() {
        return notlar;
    }

    public List<String> getHaftaIciSaatler() {
        return haftaIciSaatler;
    }

    public List<String> getHaftaSonuSaatler() {
        return haftaSonuSaatler;
    }

    public List<DurakNoktasi> getDuraklar() {
        return duraklar;
    }
}