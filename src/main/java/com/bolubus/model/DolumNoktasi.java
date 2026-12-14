package com.bolubus.model;

import jakarta.persistence.Entity;

@Entity
public class DolumNoktasi extends KonumNoktasi {

    private String calismaSaatleri;
    private boolean kartSatisVarMi;

    public DolumNoktasi() {
    }

    public DolumNoktasi(String ad, double enlem, double boylam, String adres, String calismaSaatleri, boolean kartSatisVarMi) {
        super(ad, enlem, boylam, adres);
        this.calismaSaatleri = calismaSaatleri;
        this.kartSatisVarMi = kartSatisVarMi;
    }

    public String getCalismaSaatleri() {
        return calismaSaatleri;
    }

    public void setCalismaSaatleri(String calismaSaatleri) {
        this.calismaSaatleri = calismaSaatleri;
    }

    public boolean isKartSatisVarMi() {
        return kartSatisVarMi;
    }

    public void setKartSatisVarMi(boolean kartSatisVarMi) {
        this.kartSatisVarMi = kartSatisVarMi;
    }

    @Override
    public String getKategoriBilgisi() {
        return kartSatisVarMi ? "Dolum ve Kart Satış Noktası" : "BoluKart Dolum Noktası";
    }
}
