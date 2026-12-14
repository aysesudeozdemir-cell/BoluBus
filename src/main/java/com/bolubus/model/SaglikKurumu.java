package com.bolubus.model;

public class SaglikKurumu {

    public static final String HASTANE = "HASTANE";
    public static final String ECZANE = "ECZANE";
    public static final String ASM = "ASM";

    private String id;
    private String tur;
    private String ad;
    private String ilce = "MERKEZ";
    private String adres = "";
    private String telefon = "";
    private String nobetSaati = "";
    private String aciklama = "";
    private String tip = "";
    private String durum = "";
    private String calismaSaati = "";
    private String hatlar = "";
    private String etiketler = "";
    private double enlem;
    private double boylam;
    private boolean nobetci;
    private boolean acil24;
    private boolean yedek;

    public SaglikKurumu() {
    }

    public static SaglikKurumu hastane(String id, String ad, String adres, String telefon,
            double enlem, double boylam, String aciklama) {
        SaglikKurumu k = new SaglikKurumu();
        k.id = id;
        k.tur = HASTANE;
        k.ad = ad;
        k.adres = adres;
        k.telefon = telefon;
        k.enlem = enlem;
        k.boylam = boylam;
        k.aciklama = aciklama;
        k.acil24 = true;
        return k;
    }

    public static SaglikKurumu asm(String id, String ad, String adres, String telefon,
            double enlem, double boylam, String aciklama) {
        SaglikKurumu k = new SaglikKurumu();
        k.id = id;
        k.tur = ASM;
        k.ad = ad;
        k.adres = adres;
        k.telefon = telefon;
        k.enlem = enlem;
        k.boylam = boylam;
        k.aciklama = aciklama;
        return k;
    }

    public static SaglikKurumu eczane(String id, String ad, String adres, String telefon,
            double enlem, double boylam, String nobetSaati,
            String aciklama, boolean nobetci, boolean yedek) {
        SaglikKurumu k = new SaglikKurumu();
        k.id = id;
        k.tur = ECZANE;
        k.ad = ad;
        k.adres = adres;
        k.telefon = telefon;
        k.enlem = enlem;
        k.boylam = boylam;
        k.nobetSaati = nobetSaati;
        k.aciklama = aciklama;
        k.nobetci = nobetci;
        k.yedek = yedek;
        return k;
    }

    /**
     * Detay paneli ve kart alt satırı için ek bilgiler.
     * nobetDurumu boş değilse nobetSaati alanının üzerine yazılır (hastaneler
     * için).
     */
    public SaglikKurumu withDetay(String tip, String durum, String calismaSaati,
            String nobetDurumu, String hatlar, String etiketler) {
        this.tip = tip == null ? "" : tip;
        this.durum = durum == null ? "" : durum;
        this.calismaSaati = calismaSaati == null ? "" : calismaSaati;
        if (nobetDurumu != null && !nobetDurumu.isEmpty()) {
            this.nobetSaati = nobetDurumu;
        }
        this.hatlar = hatlar == null ? "" : hatlar;
        this.etiketler = etiketler == null ? "" : etiketler;
        return this;
    }

    public String getId() {
        return id;
    }

    public String getTur() {
        return tur;
    }

    public String getAd() {
        return ad;
    }

    public String getIlce() {
        return ilce;
    }

    public String getAdres() {
        return adres;
    }

    public String getTelefon() {
        return telefon;
    }

    public String getNobetSaati() {
        return nobetSaati;
    }

    public String getAciklama() {
        return aciklama;
    }

    public String getTip() {
        return tip;
    }

    public String getDurum() {
        return durum;
    }

    public String getCalismaSaati() {
        return calismaSaati;
    }

    public String getHatlar() {
        return hatlar;
    }

    public String getEtiketler() {
        return etiketler;
    }

    public double getEnlem() {
        return enlem;
    }

    public double getBoylam() {
        return boylam;
    }

    public boolean isNobetci() {
        return nobetci;
    }

    public boolean isAcil24() {
        return acil24;
    }

    public boolean isYedek() {
        return yedek;
    }
}