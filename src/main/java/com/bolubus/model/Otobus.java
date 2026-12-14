package com.bolubus.model;

public class Otobus {
    private String aracKodu; // Örn: 14-03
    private String hatKodu; // Örn: 14
    private double mevcutEnlem;
    private double mevcutBoylam;
    private int hedefDurakIndex;
    private int kalanDakika;
    private double ilerlemeOrani; // 0.0 - 1.0 arası iki durak arası konum

    public Otobus() {
    }

    public Otobus(String aracKodu, String hatKodu, int hedefDurakIndex, int kalanDakika, double enlem, double boylam) {
        this.aracKodu = aracKodu;
        this.hatKodu = hatKodu;
        this.hedefDurakIndex = hedefDurakIndex;
        this.kalanDakika = kalanDakika;
        this.mevcutEnlem = enlem;
        this.mevcutBoylam = boylam;
        this.ilerlemeOrani = 0.0;
    }

    public String getAracKodu() {
        return aracKodu;
    }

    public void setAracKodu(String aracKodu) {
        this.aracKodu = aracKodu;
    }

    public String getHatKodu() {
        return hatKodu;
    }

    public void setHatKodu(String hatKodu) {
        this.hatKodu = hatKodu;
    }

    public double getMevcutEnlem() {
        return mevcutEnlem;
    }

    public void setMevcutEnlem(double mevcutEnlem) {
        this.mevcutEnlem = mevcutEnlem;
    }

    public double getMevcutBoylam() {
        return mevcutBoylam;
    }

    public void setMevcutBoylam(double mevcutBoylam) {
        this.mevcutBoylam = mevcutBoylam;
    }

    public int getHedefDurakIndex() {
        return hedefDurakIndex;
    }

    public void setHedefDurakIndex(int hedefDurakIndex) {
        this.hedefDurakIndex = hedefDurakIndex;
    }

    public int getKalanDakika() {
        return kalanDakika;
    }

    public void setKalanDakika(int kalanDakika) {
        this.kalanDakika = kalanDakika;
    }

    public double getIlerlemeOrani() {
        return ilerlemeOrani;
    }

    public void setIlerlemeOrani(double ilerlemeOrani) {
        this.ilerlemeOrani = ilerlemeOrani;
    }
}