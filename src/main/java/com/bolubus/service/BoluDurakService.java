package com.bolubus.service;

import com.bolubus.model.Durak;
import com.bolubus.model.Durak.Gelis;
import com.bolubus.model.Guzergah;
import com.bolubus.model.Guzergah.DurakNoktasi;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BoluDurakService {

    private final BoluOtobusService otobusService;

    public BoluDurakService(BoluOtobusService otobusService) {
        this.otobusService = otobusService;
    }

    public List<Durak> yakinDuraklar(double lat, double lng) {
        Map<String, double[]> koordinatMap = new LinkedHashMap<>();
        Map<String, Set<String>> durakHatMap = new LinkedHashMap<>();
        Map<String, List<Gelis>> durakGelisMap = new LinkedHashMap<>();

        for (Guzergah hat : otobusService.getHatlar()) {
            String hatKodu = hat.getHatKodu();
            List<DurakNoktasi> noktalar = hat.getDuraklar();
            if (noktalar == null || noktalar.isEmpty())
                continue;

            String sonDurak = noktalar.get(noktalar.size() - 1).getAd();
            int siklik = hat.getSeferSikligiDk() > 0 ? hat.getSeferSikligiDk() : 20;

            for (int i = 0; i < noktalar.size(); i++) {
                DurakNoktasi dn = noktalar.get(i);
                String ad = dn.getAd();

                koordinatMap.putIfAbsent(ad, new double[] { dn.getEnlem(), dn.getBoylam() });
                durakHatMap.computeIfAbsent(ad, k -> new LinkedHashSet<>()).add(hatKodu);

                int tahminiDk = Math.max(2, (i * 2) % siklik + 2);
                durakGelisMap.computeIfAbsent(ad, k -> new ArrayList<>())
                        .add(new Gelis(
                                hatKodu,
                                hat.getHatAdi(),
                                sonDurak + " Yönü",
                                tahminiDk,
                                tahminiDk <= 4 ? "Yaklaşıyor" : "Seferde",
                                tahminiDk + siklik));
            }
        }

        List<Durak> sonuc = new ArrayList<>();
        int durakNo = 101;

        for (Map.Entry<String, double[]> entry : koordinatMap.entrySet()) {
            String ad = entry.getKey();
            double dLat = entry.getValue()[0];
            double dLng = entry.getValue()[1];
            int mesafeMetre = (int) Math.round(otobusService.mesafeKm(lat, lng, dLat, dLng) * 1000.0);

            List<Gelis> gelisler = durakGelisMap.getOrDefault(ad, List.of());
            gelisler.sort(Comparator.comparingInt(Gelis::dk));

            sonuc.add(new Durak(
                    durakNo++,
                    ad,
                    "Bolu Merkez / Hat Güzergahı",
                    dLat,
                    dLng,
                    new ArrayList<>(durakHatMap.getOrDefault(ad, Set.of())),
                    mesafeMetre,
                    gelisler));
        }

        sonuc.sort(Comparator.comparingInt(Durak::getMesafe));
        return sonuc;
    }
}