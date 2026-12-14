package com.bolubus.service;

import com.bolubus.model.Guzergah;
import com.bolubus.model.Guzergah.DurakNoktasi;
import com.bolubus.model.Otobus;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BoluOtobusService {

    private final List<Guzergah> hatlar = new ArrayList<>();
    private static final Map<String, double[]> KOORDINATLAR = new HashMap<>();

    static {
        // Merkez / İtfaiye / Çarşı / D-100 Hattı
        KOORDINATLAR.put("İtfaiye", new double[] { 40.7285, 31.6138 });
        KOORDINATLAR.put("İtfaiye (Eski İtfaiye)", new double[] { 40.7285, 31.6138 });
        KOORDINATLAR.put("Asmalı Durak", new double[] { 40.7312, 31.6112 });
        KOORDINATLAR.put("Asmalı", new double[] { 40.7312, 31.6112 });
        KOORDINATLAR.put("Dominos", new double[] { 40.7324, 31.6095 });
        KOORDINATLAR.put("Park Kafe", new double[] { 40.7332, 31.6082 });
        KOORDINATLAR.put("Merkez Durak", new double[] { 40.7345, 31.6068 });
        KOORDINATLAR.put("Dörtyol", new double[] { 40.7328, 31.6090 });
        KOORDINATLAR.put("İzzet Baysal Caddesi / Dörtyol", new double[] { 40.7328, 31.6090 });
        KOORDINATLAR.put("Belediye Meydanı / Stadyum", new double[] { 40.7338, 31.6052 });
        KOORDINATLAR.put("Stadyum / Belediye Meydanı", new double[] { 40.7338, 31.6052 });
        KOORDINATLAR.put("Karaçayır Parkı", new double[] { 40.7272, 31.6145 });
        KOORDINATLAR.put("Siteler Camii", new double[] { 40.7295, 31.6125 });
        KOORDINATLAR.put("Siteler", new double[] { 40.7295, 31.6125 });
        KOORDINATLAR.put("Aslahattin", new double[] { 40.7358, 31.6050 });
        KOORDINATLAR.put("Kızılay", new double[] { 40.7368, 31.6035 });
        KOORDINATLAR.put("SGK", new double[] { 40.7380, 31.6015 });
        KOORDINATLAR.put("Atatürk Orman Parkı", new double[] { 40.7392, 31.5990 });
        KOORDINATLAR.put("Orman Parkı (Atatürk Orman Parkı)", new double[] { 40.7392, 31.5990 });
        KOORDINATLAR.put("Atatürk Orman Parkı-1", new double[] { 40.7398, 31.5975 });
        KOORDINATLAR.put("Öğretmenevi / Heykel", new double[] { 40.7355, 31.6030 });
        KOORDINATLAR.put("Hisar Taksi", new double[] { 40.7375, 31.5955 });
        KOORDINATLAR.put("Belediye Konuk Evi", new double[] { 40.7382, 31.5930 });
        KOORDINATLAR.put("Abant İzzet Baysal Üniversitesi Şehir Yerleşkesi", new double[] { 40.7390, 31.5905 });
        KOORDINATLAR.put("İki Yıllık (BAİBÜ Şehir Yerleşkesi / Meslek Yüksekokulu)", new double[] { 40.7390, 31.5905 });
        KOORDINATLAR.put("Bahçelievler-Çamlı Camii", new double[] { 40.7395, 31.5865 });
        KOORDINATLAR.put("Alt Geçit Benzinlik", new double[] { 40.7402, 31.5840 });
        KOORDINATLAR.put("Soylu Otel", new double[] { 40.7408, 31.5815 });
        KOORDINATLAR.put("Çizmeci Petrol", new double[] { 40.7415, 31.5780 });
        KOORDINATLAR.put("Çizmeci Petrol / Otel", new double[] { 40.7415, 31.5780 });
        KOORDINATLAR.put("Safir Sk.", new double[] { 40.7422, 31.5835 });
        KOORDINATLAR.put("Bolu Otogarı", new double[] { 40.7445, 31.6195 });
        KOORDINATLAR.put("14 Burda AVM", new double[] { 40.7372, 31.5885 });
        KOORDINATLAR.put("Otogar / 14 Burda AVM", new double[] { 40.7372, 31.5885 });
        KOORDINATLAR.put("Paşakent Sitesi", new double[] { 40.7385, 31.5830 });
        KOORDINATLAR.put("Fen Lisesi", new double[] { 40.7400, 31.5795 });
        KOORDINATLAR.put("Özdilek", new double[] { 40.7420, 31.5735 });
        KOORDINATLAR.put("Gölyüzü Kavşak", new double[] { 40.7372, 31.5985 });
        KOORDINATLAR.put("Ruh Sağlığı", new double[] { 40.7376, 31.6002 });
        KOORDINATLAR.put("Atatürk İlkokulu", new double[] { 40.7362, 31.6042 });
        KOORDINATLAR.put("Yurtkur", new double[] { 40.7352, 31.6058 });

        // Paşaköy - Üniversite Kavşağı - Gölköy Kampüsü
        KOORDINATLAR.put("Paşaköy", new double[] { 40.7345, 31.5740 });
        KOORDINATLAR.put("Paşaköy Kavşağı", new double[] { 40.7330, 31.5690 });
        KOORDINATLAR.put("Gücükdere", new double[] { 40.7310, 31.5630 });
        KOORDINATLAR.put("Altınyıldız", new double[] { 40.7285, 31.5560 });
        KOORDINATLAR.put("Çamlıçeşme", new double[] { 40.7260, 31.5490 });
        KOORDINATLAR.put("Üniversite Kavşak", new double[] { 40.7225, 31.5410 });
        KOORDINATLAR.put("Üniversite Kavşağı", new double[] { 40.7225, 31.5410 });
        KOORDINATLAR.put("Hastane (İzzet Baysal Eğitim ve Araştırma Hastanesi)", new double[] { 40.7165, 31.5255 });
        KOORDINATLAR.put("İzzet Baysal Eğitim ve Araştırma Hastanesi", new double[] { 40.7165, 31.5255 });
        KOORDINATLAR.put("BAİBÜ Tıp / Eğitim ve Araştırma Hastanesi", new double[] { 40.7165, 31.5255 });
        KOORDINATLAR.put("A Kapısı", new double[] { 40.7152, 31.5220 });
        KOORDINATLAR.put("Kütüphane", new double[] { 40.7138, 31.5192 });
        KOORDINATLAR.put("Rektörlük", new double[] { 40.7130, 31.5175 });
        KOORDINATLAR.put("Kültür Merkezi", new double[] { 40.7122, 31.5158 });
        KOORDINATLAR.put("BAİBÜ Merkez Durak", new double[] { 40.7112, 31.5135 });
        KOORDINATLAR.put("Üniversite (BAİBÜ Gölköy Kampüsü)", new double[] { 40.7112, 31.5135 });
        KOORDINATLAR.put("Mimarlık Fakültesi", new double[] { 40.7102, 31.5115 });
        KOORDINATLAR.put("Fen-Edebiyat", new double[] { 40.7095, 31.5098 });

        // 7 Numaralı Hat Durakları
        KOORDINATLAR.put("Benzinlik (Petrol Ofisi)", new double[] { 40.7335, 31.6085 });
        KOORDINATLAR.put("Migros Durak", new double[] { 40.7342, 31.6040 });
        KOORDINATLAR.put("Kasap", new double[] { 40.7318, 31.5980 });
        KOORDINATLAR.put("Çetinkaya", new double[] { 40.7305, 31.5920 });
        KOORDINATLAR.put("Damla", new double[] { 40.7288, 31.5840 });
        KOORDINATLAR.put("Yarenler", new double[] { 40.7265, 31.5720 });
        KOORDINATLAR.put("Avşar Yurdu", new double[] { 40.7215, 31.5460 });

        // Sağlık Mah. / Çıkınlar / Akpınar / Karamanlı
        KOORDINATLAR.put("Sağlık Mahallesi Son Durak", new double[] { 40.7465, 31.6155 });
        KOORDINATLAR.put("Şehit Murat Paçal", new double[] { 40.7445, 31.6135 });
        KOORDINATLAR.put("Sağlık Camii", new double[] { 40.7425, 31.6115 });
        KOORDINATLAR.put("Dodurga Yolu", new double[] { 40.7405, 31.6100 });
        KOORDINATLAR.put("Dodurga Yolu Kavşağı", new double[] { 40.7405, 31.6100 });
        KOORDINATLAR.put("Akpınar", new double[] { 40.7375, 31.6085 });
        KOORDINATLAR.put("Karamanlı", new double[] { 40.7355, 31.6068 });
        KOORDINATLAR.put("Çıkınlar / Tepecik Son Durak", new double[] { 40.7480, 31.6220 });
        KOORDINATLAR.put("Tepecik Camii", new double[] { 40.7450, 31.6180 });

        // Kalıcı Konutlar / Yaşamkent / Kılıçarslan / Huzurevi
        KOORDINATLAR.put("Huzurevi", new double[] { 40.7318, 31.5965 });
        KOORDINATLAR.put("İzzet Baysal Anadolu Lisesi", new double[] { 40.7315, 31.5890 });
        KOORDINATLAR.put("Kalıcı Konutlar Kavşağı", new double[] { 40.7322, 31.5785 });
        KOORDINATLAR.put("Yaşamkent", new double[] { 40.7305, 31.5725 });
        KOORDINATLAR.put("Kılıçarslan", new double[] { 40.7285, 31.5665 });
        KOORDINATLAR.put("Kılıçarslan Camii", new double[] { 40.7275, 31.5640 });
        KOORDINATLAR.put("Kılıçarslan / Dağkent Son Durak", new double[] { 40.7245, 31.5520 });

        // 22 Abant Hattı Durakları
        KOORDINATLAR.put("Yukarı Karaköy", new double[] { 40.7240, 31.5450 });
        KOORDINATLAR.put("Dağkent-1", new double[] { 40.7235, 31.5495 });
        KOORDINATLAR.put("Dağkent", new double[] { 40.7230, 31.5470 });
        KOORDINATLAR.put("Dağkent 2.Etap-2", new double[] { 40.7222, 31.5460 });
        KOORDINATLAR.put("Yumrukaya Merkez", new double[] { 40.7195, 31.4980 });
        KOORDINATLAR.put("Yumrukaya", new double[] { 40.7185, 31.4920 });
        KOORDINATLAR.put("Tokadi Hayrettin", new double[] { 40.7150, 31.4720 });
        KOORDINATLAR.put("Benzinlik", new double[] { 40.7120, 31.4550 });
        KOORDINATLAR.put("Abant Gişeler", new double[] { 40.6950, 31.4250 });
        KOORDINATLAR.put("Ömerler Sapak", new double[] { 40.6820, 31.3950 });
        KOORDINATLAR.put("Akçaalan", new double[] { 40.6650, 31.3650 });
        KOORDINATLAR.put("Yukarı Akçaalan", new double[] { 40.6520, 31.3450 });
        KOORDINATLAR.put("Dereceören", new double[] { 40.6350, 31.3180 });
        KOORDINATLAR.put("Abant", new double[] { 40.6085, 31.2810 });

        // 23 Karacasu - Gölcük Hattı Durakları
        KOORDINATLAR.put("İzzet Baysal Fizik Tedavi ve Rehabilitasyon Hastanesi (Karacasu)",
                new double[] { 40.6945, 31.6215 });
        KOORDINATLAR.put("İzzet Baysal Fizik Tedavi ve Rehabilitasyon Hastanesi", new double[] { 40.6945, 31.6215 });
        KOORDINATLAR.put("Karacasu Merkez", new double[] { 40.6915, 31.6240 });
        KOORDINATLAR.put("Karacasu Kaplıcaları / Oteller Bölgesi", new double[] { 40.6880, 31.6265 });
        KOORDINATLAR.put("Gölcük Tabiat Parkı Son Durak", new double[] { 40.6565, 31.6260 });
    }

    private static List<DurakNoktasi> durakListesi(String... adlar) {
        List<DurakNoktasi> liste = new ArrayList<>();
        for (String ad : adlar) {
            double[] k = KOORDINATLAR.getOrDefault(ad, new double[] { 40.7345, 31.6068 });
            liste.add(new DurakNoktasi(ad, k[0], k[1], 0));
        }
        return liste;
    }

    @PostConstruct
    public void verileriYukle() {
        hatlar.clear();

        // 5B | 14 Burda Avm
        hatlar.add(new Guzergah(
                "5B",
                "5B | 14 Burda Avm",
                "Merkez",
                "Eski İtfaiye (Karaçayır) ↔ 14 Burda AVM",
                0,
                "Hafta İçi: 07:55 - 22:15 | Hafta Sonu: 22:15 (14 Burda)",
                List.of(
                        "Not: Haftasonu araçları Avm arka kapısı (taksi durağı yanı) durağına uğramamaktadır.",
                        "Not: 15.50 aracı Altındağ İmam Hatip Lisesi önünden kalkmaktadır.",
                        "Sefer süresi: 17 dakika da sürmüş 35 dakika da sürmüş, anlamadım yahu."),
                List.of(
                        "ESKİ İTFAİYE(KARAÇAYIR): 07:55, 15:15, 22:15",
                        "14 BURDA: 08:30, 15:50"),
                List.of(
                        "14 BURDA: 22:15"),
                durakListesi(
                        "İtfaiye", "Asmalı Durak", "Dominos", "Park Kafe", "Merkez Durak",
                        "Aslahattin", "Kızılay", "SGK", "Atatürk Orman Parkı",
                        "Atatürk Orman Parkı-1", "Hisar Taksi", "Belediye Konuk Evi",
                        "Abant İzzet Baysal Üniversitesi Şehir Yerleşkesi", "Bahçelievler-Çamlı Camii",
                        "Soylu Otel", "Çizmeci Petrol", "Safir Sk.", "Bolu Otogarı", "14 Burda AVM",
                        "Paşaköy", "Gücükdere", "Altınyıldız", "Çamlıçeşme", "Üniversite Kavşak",
                        "Paşakent Sitesi", "Fen Lisesi", "Gölyüzü Kavşak", "Ruh Sağlığı",
                        "Atatürk İlkokulu", "Yurtkur")));

        // 7 | BAİBÜ Kampüs - Merkez
        hatlar.add(new Guzergah(
                "7",
                "7 | BAİBÜ Kampüs - Merkez",
                "Kampüs",
                "Benzinlik (Petrol Ofisi) / Merkez ↔ BAİBÜ Gölköy Kampüsü",
                15,
                "İlk Sefer: 07:00 | Son Sefer: 23:00 (Hafta İçi: 15 dk, Hafta Sonu: 30 dk)",
                List.of(
                        "Not: Bolu Abant İzzet Baysal Üniversitesi Tıp Fakültes'nden geçer.",
                        "Sefer süresi: yaklaşık 30 dakika"),
                List.of(
                        "MERKEZ: 07:00 - 23:00 (15 dakikada bir)",
                        "KAMPÜS: 07:30, 07:50, 08:00 - 21:00 (15 dk ara), 21:30, 22:00, 22:30, 23:00"),
                List.of(
                        "MERKEZ: 07:30 - 23:00 (30 dakikada bir)",
                        "KAMPÜS: 08:00 - 23:00 (30 dakikada bir)"),
                durakListesi(
                        "Benzinlik (Petrol Ofisi)", "Migros Durak", "Siteler", "Asmalı",
                        "Kasap", "Çetinkaya", "Damla", "Yarenler", "Avşar Yurdu",
                        "Hastane (İzzet Baysal Eğitim ve Araştırma Hastanesi)",
                        "Üniversite (BAİBÜ Gölköy Kampüsü)")));

        // 10 | İzzet Baysal Devlet Hastanesi – Çıkınlar Mh. – Köroğlu Mh. – 500 Evler
        hatlar.add(new Guzergah(
                "10",
                "10 | İzzet Baysal Devlet Hastanesi – Çıkınlar Mh. – Köroğlu Mh. – 500 Evler",
                "Kampüs",
                "Sağlık Mahallesi / Merkez ↔ BAİBÜ Kampüs",
                0,
                "Hafta İçi: 07:00 - 22:45 | Hafta Sonu: 07:00 - 22:45",
                List.of(
                        "Sefer süresi: yaklaşık 35 ila 45 dakika arasında değişmektedir."),
                List.of(
                        "İ.B. DEVLET HASTANESİ: 07:00 DT, 07:30, 07:45, 08:00, 08:30, 09:00, 09:20, 09:40 DT, 10:00, 10:30, 11:00, 11:30, 12:00, 12:30, 13:05DT, 13:30, 14:00DT, 14:30, 15:00, 15:20DT, 15:40, 16:05, 16:20, 16:40, 17:00, 17:20, 17:45, 18:00DT, 18:30, 19:00, 19:30, 20:15, 21:15, 22:15",
                        "500 EVLER: 07:00, 07:15, 07:35, 07:45, 08:05, 08:15, 08:45, 09:20, 09:40, 10:00, 10:20, 10:40, 11:15, 11:45, 12:15, 12:45, 13:15, 13:50, 14:15, 14:45, 15:15, 15:45, 16:00, 16:20, 16:55, 17:15, 17:30, 17:45, 18:00, 18:25, 18:45, 19:10, 19:45, 20:15, 20:45, 21:45, 22:45"),
                List.of(
                        "İ.B. DEVLET HASTANESİ: 07:00 DT, 07:45, 08:00 - 19:00 (30 dk ara), 20:15, 21:15, 22:15",
                        "500 EVLER: 07:15 - 19:15 (30 dk ara), 19:45, 20:45, 21:45, 22:45"),
                durakListesi(
                        "Sağlık Mahallesi Son Durak", "Şehit Murat Paçal", "Sağlık Camii",
                        "Dodurga Yolu", "Akpınar", "Karamanlı", "Stadyum / Belediye Meydanı",
                        "Dörtyol", "Asmalı Durak", "Huzurevi", "İzzet Baysal Anadolu Lisesi",
                        "Kalıcı Konutlar Kavşağı", "Yaşamkent", "Kılıçarslan", "Paşaköy Kavşağı",
                        "Çamlıçeşme", "Üniversite Kavşağı",
                        "İzzet Baysal Eğitim ve Araştırma Hastanesi", "A Kapısı", "Kütüphane",
                        "Rektörlük", "Kültür Merkezi", "BAİBÜ Merkez Durak",
                        "Mimarlık Fakültesi", "Fen-Edebiyat", "Siteler Camii", "Karaçayır Parkı")));

        // 11 | İzzet Baysal Devlet Hastanesi – İzzet Baysal Mah. – Sanayi
        hatlar.add(new Guzergah(
                "11",
                "11 | İzzet Baysal Devlet Hastanesi – İzzet Baysal Mah. – Sanayi",
                "Merkez",
                "Çıkınlar / Tepecik Son Durak ↔ Merkez Durak",
                0,
                "Hafta İçi: 07:00 - 20:05 | Hafta Sonu: 07:15 - 20:15",
                List.of(
                        "Not: Haftasonu 'H' saatlerde hastanelerer gidecektir. (Köroğlu Devlet Hastanesi - Çağsu Hastanesi)",
                        "Not: Hastane kalkışı 08.10 seferi Kaya Marketten kalkış yapmaktadır.",
                        "Sefer süresi: yaklaşık 20 ila 30 dakika arasında değişmektedir."),
                List.of(
                        "İ.B. DEVLET HASTANESİ: 07:30, 07:55, 08:10, 08:20, 08:40, 09:00, 09:20, 09:40, 10:10, 10:30, 10:50, 11:10, 11:30, 11:50, 12:10, 12:30, 12:50, 13:20, 13:40, 14:00, 14:20, 14:40, 15:00, 15:20, 15:40, 16:05, 16:20, 16:40, 17:10, 17:30, 18:10, 18:40, 19:00, 19:15, 20:05",
                        "SANAYİ: 07:00, 07:30, 08:10, 08:30, 08:50, 09:10, 09:30, 09:50, 10:10, 10:30, 10:50, 11:10, 11:30, 11:50, 12:10, 12:30, 13:00, 13:20, 13:40, 14:00, 14:20, 14:40, 15:00, 15:20, 15:40, 16:00, 16:15, 16:40, 17:00, 17:30, 18:10, 18:45, 19:15, 20:00"),
                List.of(
                        "İ.B. DEVLET HASTANESİ: 07:15 H, 08:15, 09:15, 10:15, 11:15 H, 12:15, 13:15, 14:15, 15:15, 16:15, 17:15 H, 18:15, 19:30",
                        "SANAYİ: 07:30 - 19:30 (saat başı buçuklarda), 20:15"),
                durakListesi(
                        "Çıkınlar / Tepecik Son Durak", "Tepecik Camii", "Dodurga Yolu Kavşağı",
                        "Akpınar", "Karamanlı", "Stadyum / Belediye Meydanı",
                        "İzzet Baysal Caddesi / Dörtyol", "Asmalı Durak", "Karaçayır Parkı",
                        "Siteler Camii", "Merkez Durak")));

        // 13 | Kılıçarslan – Kültür – Köroğlu Hastanesi – Merkez
        hatlar.add(new Guzergah(
                "13",
                "13 | Kılıçarslan – Kültür – Köroğlu Hastanesi – Merkez",
                "Merkez",
                "Kılıçarslan / Dağkent Son Durak ↔ Merkez Durak",
                0,
                "Hafta İçi: 07:10 - 18:40",
                List.of(
                        "Not: 07.10 Salıbeyler Toki'den hareket edecek. (Sefer saatlerinde ST ile belirtilmiştir.)",
                        "Not: 16.30 - 18.10'da merkezden hareket edecek olan araç Salıbeyler Toki'ye çıkacaktır.",
                        "Sefer saatleri: yaklaşık 25 ila 35 dakika arasında değişmektedir."),
                List.of(
                        "MERKEZ: 07:30, 08:00, 09:15, 10:15, 12:15, 14:15, 15:15, 16:00, 16:30 ST, 17:00, 18:10 ST, 18:40",
                        "KILIÇARSLAN: 07:10 ST, 08:00, 08:30, 09:45, 10:45, 12:45, 14:45, 15:45, 16:30, 17:00, 17:30"),
                List.of(),
                durakListesi(
                        "Kılıçarslan / Dağkent Son Durak", "Kılıçarslan Camii", "Yaşamkent",
                        "Kalıcı Konutlar Kavşağı", "İzzet Baysal Anadolu Lisesi", "Huzurevi",
                        "Asmalı Durak", "Dörtyol", "Belediye Meydanı / Stadyum",
                        "Karaçayır Parkı", "Siteler Camii", "Merkez Durak")));

        // 15 | D-100 – BAİBÜ Kampüs – Merkez
        hatlar.add(new Guzergah(
                "15",
                "15 | D-100 – BAİBÜ Kampüs – Merkez",
                "Kampüs",
                "Orman Parkı / Sanayi ↔ BAİBÜ Gölköy Kampüsü",
                15,
                "Hafta İçi: 07:00 - 23:00 | Hafta Sonu: 07:30 - 23:00",
                List.of(
                        "Not: Kampüsten hareket eden saat başı araçları, kampüsten terminale gidecek yolcu varsa terminale uğrayacaktır.",
                        "Not: Araçlar Sanayi Durağından (Petrol Ofisi Karşısı) hareket etmektedir.",
                        "Not: 14.12.2026 tarihi itibariyla Köroğlu Düğün Salonu yanı (Şair Şinasi Sk.) kalkış yeridir. Atatürk Orman Parkı (D-100) güzergahını kullanacaktır.",
                        "Tek Yön Tur Süresi: Yaklaşık 30 dakika"),
                List.of(
                        "SANAYİ: 07:00 - 17:00 (15 dk ara), 17:30 - 22:30 (30 dk ara)",
                        "KAMPÜS: 07:30, 08:00 - 17:45 (15 dk ara), 18:00 - 23:00 (30 dk ara)"),
                List.of(
                        "SANAYİ: 07:30 - 17:30 (30 dk ara), 18:30, 19:30, 20:30, 21:30, 22:15",
                        "KAMPÜS: 08:00 - 18:00 (30 dk ara), 19:00, 20:00, 21:00, 22:00, 23:00"),
                durakListesi(
                        "Orman Parkı (Atatürk Orman Parkı)", "Öğretmenevi / Heykel", "Hisar Taksi",
                        "İki Yıllık (BAİBÜ Şehir Yerleşkesi / Meslek Yüksekokulu)",
                        "Alt Geçit Benzinlik", "Soylu Otel", "Çizmeci Petrol / Otel",
                        "Fen Lisesi", "Özdilek", "Otogar / 14 Burda AVM",
                        "Hastane (İzzet Baysal Eğitim ve Araştırma Hastanesi)",
                        "Üniversite (BAİBÜ Gölköy Kampüsü)")));

        // 22 | Abant – Merkez
        hatlar.add(new Guzergah(
                "22",
                "22 | Abant – Merkez",
                "Merkez",
                "İtfaiye (Karaçayır) ↔ Abant",
                0,
                "Hafta İçi: 07:30 - 17:00 | Hafta Sonu: 07:30 - 17:00",
                List.of(
                        "Sefer süresi: yaklaşık 54 dakika"),
                List.of(
                        "ABANT: 09:00, 17:00",
                        "ESKİ İTFAİYE(KARAÇAYIR): 07:30, 13:00"),
                List.of(
                        "ABANT: 09:00, 13:00, 17:00",
                        "ESKİ İTFAİYE (KARAÇAYIR): 07:30, 11:00, 13:00, 15:00"),
                durakListesi(
                        "İtfaiye", "Asmalı Durak", "Dominos", "Park Kafe", "Merkez Durak",
                        "Aslahattin", "Kızılay", "SGK", "Atatürk Orman Parkı",
                        "Atatürk Orman Parkı-1", "Hisar Taksi", "Belediye Konuk Evi",
                        "Abant İzzet Baysal Üniversitesi Şehir Yerleşkesi", "Bahçelievler-Çamlı Camii",
                        "Soylu Otel", "Çizmeci Petrol", "Safir Sk.", "Bolu Otogarı", "14 Burda AVM",
                        "Paşaköy", "Gücükdere", "Altınyıldız", "Çamlıçeşme", "Yukarı Karaköy",
                        "Dağkent-1", "Dağkent", "Yumrukaya Merkez", "Yumrukaya",
                        "Tokadi Hayrettin", "Benzinlik", "Abant Gişeler", "Ömerler Sapak",
                        "Akçaalan", "Yukarı Akçaalan", "Dereceören", "Abant",
                        "Dağkent 2.Etap-2", "Üniversite Kavşak", "Paşakent Sitesi",
                        "Fen Lisesi", "Gölyüzü Kavşak", "Ruh Sağlığı", "Atatürk İlkokulu", "Yurtkur")));

        // 23 | Gölcük – Merkez
        hatlar.add(new Guzergah(
                "23",
                "23 | Gölcük – Merkez",
                "Merkez",
                "İtfaiye / Merkez ↔ Karacasu – Gölcük Tabiat Parkı",
                0,
                "Hafta İçi: İptal | Hafta Sonu: 11:00 - 17:00",
                List.of(
                        "Not: Hava şartlarından dolayı gölcük seferleri hafta içi iptal edilmiştir.",
                        "Sefer saatleri: yaklaşık 30 ila 40 dakika arasında değişmektedir."),
                List.of(),
                List.of(
                        "MERKEZ DURAK: 11:00, 12:00",
                        "GÖLCÜK: 15:00, 17:00"),
                durakListesi(
                        "İtfaiye (Eski İtfaiye)", "Asmalı Durak", "Dörtyol",
                        "Belediye Meydanı / Stadyum", "Karaçayır Parkı", "Siteler Camii",
                        "İzzet Baysal Fizik Tedavi ve Rehabilitasyon Hastanesi (Karacasu)",
                        "Karacasu Merkez", "Karacasu Kaplıcaları / Oteller Bölgesi",
                        "Gölcük Tabiat Parkı Son Durak")));

        // 30 | Kampüs İçi Ring
        hatlar.add(new Guzergah(
                "30",
                "30 | Kampüs İçi Ring",
                "Kampüs",
                "Kampüs ve Hastane İçi Ring",
                0,
                "Hafta İçi: 07:50 - 22:20 | Hafta Sonu: Sefer Yok",
                List.of(
                        "Not: Okullar kapalıyken ring seferleri yoktur.",
                        "Not: 18.30'dan sonra İlahiyat Fakültesinden araçlar hareket etmektedir. Fakültelerden yolcuyu yurtlara ve kampüs içine geri getirmektedir.",
                        "Not: DF (Diş Fakültesi)",
                        "Sefer süresi: yaklaşık 15 dakikadır."),
                List.of(
                        "ISI MERKEZİ: 07:50 - 18:20 arası seferler, ardından 18:10, 18:35, 19:35 İLAHİYAT, 20:40 İLAHİYAT, 21:35 İLAHİYAT, 22:20 İLAHİYAT",
                        "SEYYİDE NEFİSE YURDU: 08:00 - 17:50 arası seferler"),
                List.of(),
                durakListesi(
                        "İzzet Baysal Eğitim ve Araştırma Hastanesi", "A Kapısı", "Kütüphane",
                        "Rektörlük", "Kültür Merkezi", "BAİBÜ Merkez Durak",
                        "Mimarlık Fakültesi", "Fen-Edebiyat")));
    }

    public List<Guzergah> getHatlar() {
        return hatlar;
    }

    public Guzergah hatBul(String hatKodu) {
        return hatlar.stream()
                .filter(h -> h.getHatKodu().equalsIgnoreCase(hatKodu))
                .findFirst()
                .orElse(null);
    }

    public List<Otobus> hattaGoreOtobusler(String hatKodu) {
        return List.of();
    }

    public List<String> siradakiSaatler(int dakikaFarki, int siklik) {
        return List.of();
    }

    public String enYakinHatKodu(double lat, double lon) {
        if (hatlar.isEmpty())
            return "";
        String enYakin = hatlar.get(0).getHatKodu();
        double minMesafe = Double.MAX_VALUE;
        for (Guzergah h : hatlar) {
            for (DurakNoktasi d : h.getDuraklar()) {
                double m = mesafeKm(lat, lon, d.getEnlem(), d.getBoylam());
                if (m < minMesafe) {
                    minMesafe = m;
                    enYakin = h.getHatKodu();
                }
            }
        }
        return enYakin;
    }

    public double mesafeKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}