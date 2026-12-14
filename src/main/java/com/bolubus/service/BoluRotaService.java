package com.bolubus.service;

import com.bolubus.model.Guzergah;
import com.bolubus.model.Guzergah.DurakNoktasi;
import com.bolubus.model.RotaOnerisi;
import com.bolubus.model.RotaOnerisi.Durak;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BoluRotaService {

    public record Nokta(String ad, double lat, double lng) {
    }

    private final BoluOtobusService otobusService;

    public BoluRotaService(BoluOtobusService otobusService) {
        this.otobusService = otobusService;
    }

    public List<Nokta> getNoktalar() {
        Map<String, Nokta> noktaMap = new LinkedHashMap<>();
        for (Guzergah hat : otobusService.getHatlar()) {
            for (DurakNoktasi dn : hat.getDuraklar()) {
                noktaMap.putIfAbsent(dn.getAd(), new Nokta(dn.getAd(), dn.getEnlem(), dn.getBoylam()));
            }
        }
        return new ArrayList<>(noktaMap.values());
    }

    public List<RotaOnerisi> ara(String baslangic, String varis) {
        List<RotaOnerisi> sonuc = new ArrayList<>();
        if (baslangic == null || varis == null || baslangic.isBlank() || varis.isBlank()
                || baslangic.trim().equalsIgnoreCase(varis.trim())) {
            return sonuc;
        }

        String bas = baslangic.trim();
        String var = varis.trim();

        Nokta basNokta = noktaBul(bas);
        Nokta varNokta = noktaBul(var);

        // 1. Yakın Mesafe Yürüme Seçeneği (1800 metreye kadar)
        if (basNokta != null && varNokta != null) {
            int mesafeMetre = mesafeMetre(basNokta.lat(), basNokta.lng(), varNokta.lat(), varNokta.lng());
            if (mesafeMetre > 0 && mesafeMetre <= 1800) {
                int yurumeDk = Math.max(2, (int) Math.ceil(mesafeMetre / 70.0));
                List<Durak> yurumeDuraklari = List.of(
                        new Durak(basNokta.ad(), basNokta.lat(), basNokta.lng(), false, 0, null, null),
                        new Durak(varNokta.ad(), varNokta.lat(), varNokta.lng(), false, yurumeDk, null, null));
                sonuc.add(new RotaOnerisi(
                        "YÜRÜ",
                        "Yürüyerek Ulaşım (" + mesafeMetre + " m)",
                        yurumeDk,
                        "Yürüme (" + mesafeMetre + " m • ~" + yurumeDk + " dk)",
                        0.0,
                        mesafeMetre <= 700,
                        0,
                        yurumeDuraklari));
            }
        }

        // 2. Direkt Otobüs Hatları
        List<Guzergah> hatlar = otobusService.getHatlar();
        for (Guzergah hat : hatlar) {
            List<DurakNoktasi> dilim = altGuzergahBul(hat.getDuraklar(), bas, var);
            if (!dilim.isEmpty()) {
                List<Durak> durakObjeleri = dilim.stream()
                        .map(dn -> new Durak(dn.getAd(), dn.getEnlem(), dn.getBoylam(), false, null, null, null))
                        .toList();

                int tahminiSure = Math.max(5, (dilim.size() - 1) * 2);
                sonuc.add(new RotaOnerisi(
                        hat.getHatKodu(),
                        hat.getHatAdi(),
                        tahminiSure,
                        "Direkt (" + hat.getCalismaSaatleri() + ")",
                        0.0,
                        sonuc.isEmpty() || (sonuc.size() == 1 && "YÜRÜ".equals(sonuc.get(0).id())),
                        hat.getSeferSikligiDk() > 0 ? hat.getSeferSikligiDk() : 15,
                        durakObjeleri));
            }
        }

        // 3. Direkt hat yoksa: Gerçek Ortak Durak Üzerinden 1 Aktarmalı Rotalar
        boolean direktVar = sonuc.stream().anyMatch(r -> !"YÜRÜ".equals(r.id()));
        if (!direktVar) {
            Set<String> eklenenCiftler = new HashSet<>();

            for (Guzergah ilkHat : hatlar) {
                int basIdx = indexBul(ilkHat.getDuraklar(), bas);
                if (basIdx == -1)
                    continue;

                for (Guzergah ikinciHat : hatlar) {
                    if (ilkHat.getHatKodu().equals(ikinciHat.getHatKodu()))
                        continue;
                    int varIdx = indexBul(ikinciHat.getDuraklar(), var);
                    if (varIdx == -1)
                        continue;

                    String ciftAnahtar = ilkHat.getHatKodu() + "->" + ikinciHat.getHatKodu();
                    if (eklenenCiftler.contains(ciftAnahtar))
                        continue;

                    DurakNoktasi aktarmaDuragi = ortakDurakBul(ilkHat.getDuraklar(), ikinciHat.getDuraklar(), bas, var);
                    if (aktarmaDuragi != null) {
                        List<DurakNoktasi> ilkParca = altGuzergahBul(ilkHat.getDuraklar(), bas, aktarmaDuragi.getAd());
                        List<DurakNoktasi> ikinciParca = altGuzergahBul(ikinciHat.getDuraklar(), aktarmaDuragi.getAd(),
                                var);

                        if (!ilkParca.isEmpty() && !ikinciParca.isEmpty()) {
                            List<Durak> birlesikDuraklar = new ArrayList<>();
                            for (int i = 0; i < ilkParca.size(); i++) {
                                DurakNoktasi dn = ilkParca.get(i);
                                boolean aktarmaMi = (i == ilkParca.size() - 1);
                                birlesikDuraklar.add(new Durak(
                                        aktarmaMi ? dn.getAd() + " (Aktarma: Hat " + ikinciHat.getHatKodu() + ")"
                                                : dn.getAd(),
                                        dn.getEnlem(),
                                        dn.getBoylam(),
                                        false,
                                        null,
                                        aktarmaMi ? "Aktarma" : null,
                                        null));
                            }
                            for (int i = 1; i < ikinciParca.size(); i++) {
                                DurakNoktasi dn = ikinciParca.get(i);
                                birlesikDuraklar.add(
                                        new Durak(dn.getAd(), dn.getEnlem(), dn.getBoylam(), false, null, null, null));
                            }

                            int toplamSure = Math.max(10, (birlesikDuraklar.size() - 1) * 2 + 5);
                            sonuc.add(new RotaOnerisi(
                                    ilkHat.getHatKodu() + "->" + ikinciHat.getHatKodu(),
                                    "Hat " + ilkHat.getHatKodu() + " + Hat " + ikinciHat.getHatKodu() + " ("
                                            + aktarmaDuragi.getAd() + " Aktarmalı)",
                                    toplamSure,
                                    "1 Aktarma (" + aktarmaDuragi.getAd() + ")",
                                    0.0,
                                    sonuc.isEmpty(),
                                    15,
                                    birlesikDuraklar));
                            eklenenCiftler.add(ciftAnahtar);
                        }
                    }
                }
            }
        }

        // En kısa süreye göre sırala ve en hızlıyı işaretle
        sonuc.sort(Comparator.comparingInt(RotaOnerisi::sureDk));
        if (!sonuc.isEmpty()) {
            RotaOnerisi ilk = sonuc.get(0);
            sonuc.set(0, new RotaOnerisi(
                    ilk.id(), ilk.hatAdi(), ilk.sureDk(), ilk.aktarma(),
                    ilk.ucret(), true, ilk.sonrakiDk(), ilk.duraklar()));
        }

        return sonuc;
    }

    private List<DurakNoktasi> altGuzergahBul(List<DurakNoktasi> duraklar, String bas, String var) {
        int basIdx = indexBul(duraklar, bas);
        int varIdx = indexBul(duraklar, var);
        if (basIdx == -1 || varIdx == -1 || basIdx == varIdx) {
            return List.of();
        }
        List<DurakNoktasi> dilim = new ArrayList<>();
        if (basIdx < varIdx) {
            for (int i = basIdx; i <= varIdx; i++)
                dilim.add(duraklar.get(i));
        } else {
            for (int i = basIdx; i >= varIdx; i--)
                dilim.add(duraklar.get(i));
        }
        return dilim;
    }

    private DurakNoktasi ortakDurakBul(List<DurakNoktasi> h1, List<DurakNoktasi> h2, String bas, String var) {
        for (DurakNoktasi d1 : h1) {
            if (d1.getAd().equalsIgnoreCase(bas) || d1.getAd().equalsIgnoreCase(var))
                continue;
            for (DurakNoktasi d2 : h2) {
                if (d1.getAd().equalsIgnoreCase(d2.getAd())) {
                    return d1;
                }
            }
        }
        return null;
    }

    private int indexBul(List<DurakNoktasi> liste, String aranan) {
        for (int i = 0; i < liste.size(); i++) {
            if (liste.get(i).getAd().equalsIgnoreCase(aranan)) {
                return i;
            }
        }
        return -1;
    }

    private Nokta noktaBul(String ad) {
        return getNoktalar().stream()
                .filter(n -> n.ad().equalsIgnoreCase(ad))
                .findFirst()
                .orElse(null);
    }

    private int mesafeMetre(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.pow(Math.sin(dLng / 2), 2);
        return (int) Math.round(2 * 6371000 * Math.asin(Math.sqrt(a)));
    }
}