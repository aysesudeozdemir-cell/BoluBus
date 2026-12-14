package com.bolubus.model;

import jakarta.persistence.Entity;

@Entity
public class TaksiDuragi extends KonumNoktasi {

    private String telefon;

    public TaksiDuragi() {
    }

    public TaksiDuragi(String ad, double enlem, double boylam, String adres, String telefon) {
        super(ad, enlem, boylam, adres);
        this.telefon = telefon;
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    @Override
    public String getKategoriBilgisi() {
        return "Taksi Durağı";
    }
}
