package com.bolubus.model;

public class Mekan {

    public static final String TARIHI = "TARIHI";
    public static final String YEME = "YEME";
    public static final String ETKINLIK = "ETKINLIK";
    public static final String DOGA = "DOGA";

    private final String id;
    private final String kategori;
    private final String ad;

    private String bolge = "Merkez";
    private String ozet = "";
    private String aciklama = "";
    private String adres = "";
    private String telefon = "";
    private String saat = "";
    private String ucret = "";
    private String ulasim = "";
    private String etiketler = "";
    private String link = "";
    private String durum = "";
    private String siralama = "9999-12-31 23:59";
    private double enlem = 40.7360;
    private double boylam = 31.6061;
    private boolean yaklasik = true;
    private boolean canli = false;

    public Mekan(String id, String kategori, String ad) {
        this.id = id;
        this.kategori = kategori;
        this.ad = ad;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    public Mekan bolge(String v) {
        this.bolge = nz(v);
        return this;
    }

    public Mekan ozet(String v) {
        this.ozet = nz(v);
        return this;
    }

    public Mekan aciklama(String v) {
        this.aciklama = nz(v);
        return this;
    }

    public Mekan adres(String v) {
        this.adres = nz(v);
        return this;
    }

    public Mekan telefon(String v) {
        this.telefon = nz(v);
        return this;
    }

    public Mekan saat(String v) {
        this.saat = nz(v);
        return this;
    }

    public Mekan ucret(String v) {
        this.ucret = nz(v);
        return this;
    }

    public Mekan ulasim(String v) {
        this.ulasim = nz(v);
        return this;
    }

    public Mekan etiketler(String v) {
        this.etiketler = nz(v);
        return this;
    }

    public Mekan link(String v) {
        this.link = nz(v);
        return this;
    }

    public Mekan durum(String v) {
        this.durum = nz(v);
        return this;
    }

    public Mekan siralama(String v) {
        this.siralama = nz(v);
        return this;
    }

    public Mekan canli(boolean v) {
        this.canli = v;
        return this;
    }

    public Mekan konum(double enlem, double boylam, boolean yaklasik) {
        this.enlem = enlem;
        this.boylam = boylam;
        this.yaklasik = yaklasik;
        return this;
    }

    public String getId() {
        return id;
    }

    public String getKategori() {
        return kategori;
    }

    public String getAd() {
        return ad;
    }

    public String getBolge() {
        return bolge;
    }

    public String getOzet() {
        return ozet;
    }

    public String getAciklama() {
        return aciklama;
    }

    public String getAdres() {
        return adres;
    }

    public String getTelefon() {
        return telefon;
    }

    public String getSaat() {
        return saat;
    }

    public String getUcret() {
        return ucret;
    }

    public String getUlasim() {
        return ulasim;
    }

    public String getEtiketler() {
        return etiketler;
    }

    public String getLink() {
        return link;
    }

    public String getDurum() {
        return durum;
    }

    public String getSiralama() {
        return siralama;
    }

    public double getEnlem() {
        return enlem;
    }

    public double getBoylam() {
        return boylam;
    }

    public boolean isYaklasik() {
        return yaklasik;
    }

    public boolean isCanli() {
        return canli;
    }

    public String getKategoriEtiketi() {
        return switch (kategori) {
            case TARIHI -> "Tarihi & Kültür";
            case YEME -> "Yeme-İçme";
            case ETKINLIK -> "Etkinlik";
            case DOGA -> "Doğa & Park";
            default -> "Mekan";
        };
    }

    public String getIkon() {
        return switch (kategori) {
            case TARIHI -> "🏛️";
            case YEME -> "🍽️";
            case ETKINLIK -> "📅";
            case DOGA -> "🌲";
            default -> "📍";
        };
    }
}