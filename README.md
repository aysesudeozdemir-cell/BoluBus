# BoluBüs — Bolu Ulaşım ve Şehir Rehberi

> *"Bolu'da yolda olmanın en kolay hali"*

BoluBüs, Bolu ilindeki toplu taşıma hatlarını, durakları, sağlık kurumlarını, güncel duyuruları ve şehrin keşfedilecek noktalarını tek bir web arayüzünde toplayan **Java Spring Boot** tabanlı bir web uygulamasıdır.

---

## Neden Bu Uygulamayı Yaptık?

Bolu'da yaşayan öğrenciler ve şehir sakinleri olarak toplu taşıma saatlerini, güzergahları, nöbetçi eczaneleri, güncel hava durumu ile sefer duyurularını ve şehirdeki etkinlikleri takip etmek için birden fazla farklı platforma bakmak gerekiyordu. **BoluBüs** projesi, bu dağınık bilgileri tek bir çatı altında, sade ve kullanıcı dostu bir arayüzle sunarak şehir içi ulaşımı ve günlük şehir rehberi ihtiyacını kolaylaştırmak amacıyla geliştirilmiştir.

---

## Ekran Görüntüleri

| Ana Sayfa | Otobüsler |
| :---: | :---: |
| ![Ana Sayfa](screenshotsanasayfa.png) | ![Otobüsler](screenshotsotobusler.png) |

| Duraklar | Nereye Gitmek İstiyorum / Güzergah |
| :---: | :---: |
| ![Duraklar](screenshotsduraklar.png) | ![Nereye Gitmek İstiyorum](screenshotnereyegitmekistiyorum.png) |

| Sağlık | Keşfet |
| :---: | :---: |
| ![Sağlık](screenshotssaglik.png) | ![Keşfet](screenshotskesfet.png) |

| Duyurular |
| :---: |
| ![Duyurular](screenshotsduyurular.png) |

---

## Özellikler ve Sayfalar

- **Ana Sayfa (`anasayfa.html`):** Uygulamanın tüm modüllerine hızlı erişim sağlayan merkezi arayüz.
- **Otobüsler (`otobusler.html`):** Bolu içi otobüs hatları ve sefer bilgilerinin görüntülenmesi (`OtobusController`, `BoluOtobusService`).
- **Duraklar (`duraklar.html`):** Şehir içi duraklar, dolum noktaları ve harita destekli konum gösterimi (`DurakController`, `BoluDurakService`, `duraklar.js`).
- **Güzergah / Rota Önerisi (`guzergah.html`):** İki nokta arası güzergah ve rota önerisi oluşturma (`GuzergahController`, `BoluRotaService`, `guzergah.js`).
- **Sağlık (`saglik.html`):** Hastaneler ve nöbetçi eczaneler gibi sağlık kurumlarının listelenmesi, görsel ve harita detayları (`SaglikController`, `BoluSaglikService`).
- **Keşfet (`kesfet.html`):** Bolu'daki doğal güzellikler, tarihi yapılar, restoranlar ve güncel etkinliklerin görselleriyle listelenmesi (`KesfetController`, `BoluKesfetService`, `MekanGorselController`).
- **Duyurular (`duyurular.html`):** Güncel ulaşım, belediye sefer duyuruları ve hava durumu takibi (`DuyuruController`, `BoluDuyuruService`, `duyurular.js`).
- **Kullanıcı İşlemleri:** H2 veritabanı ve Spring Data JPA kullanılarak kullanıcı kayıt/giriş ve kart bakiye takip altyapısı (`AuthController`, `Kullanici`, `KullaniciRepository`).

---

## Kullanılan Teknolojiler

- **Backend:** Java, Spring Boot, Spring MVC, Spring Data JPA
- **Veritabanı:** H2 Database (`data/bolubusdb.mv.db`)
- **Frontend:** HTML5, Thymeleaf, CSS3, JavaScript
- **Proje Yönetimi:** Apache Maven (`pom.xml`)

---

## Proje Yapısı

```text
bolubus/
├── data/
│   └── bolubusdb.mv.db                      # H2 veritabanı dosyası
├── src/main/
│   ├── java/com/bolubus/
│   │   ├── BoluBusApplication.java
│   │   ├── controller/                      # Web isteklerini karşılayan kontrolcüler
│   │   ├── model/                           # Veri modelleri ve arayüzler
│   │   ├── repository/                      # Veritabanı erişim katmanı
│   │   └── service/                         # İş mantığı katmanı
│   └── resources/
│       ├── application.properties
│       ├── static/
│       │   ├── images/                      # Arka plan ve mekan/kurum görselleri
│       │   └── js/                          # duraklar.js, duyurular.js, guzergah.js
│       └── templates/                       # Thymeleaf HTML sayfaları
├── .gitignore
├── pom.xml
├── screenshotnereyegitmekistiyorum.png      # README ekran görüntüleri
├── screenshotsanasayfa.png
├── screenshotsduraklar.png
├── screenshotsduyurular.png
├── screenshotskesfet.png
├── screenshotsotobusler.png
└── screenshotssaglik.png
```

---

## Kurulum ve Çalıştırma

1. Projeyi bilgisayarınıza indirin (klonlayın):
   ```bash
   git clone [https://github.com/aysesudeozdemir-cell/BoluBus.git](https://github.com/aysesudeozdemir-cell/BoluBus.git)
   cd BoluBus
   ```
2. Projeyi bir Java IDE'si (IntelliJ IDEA, Eclipse, VS Code vb.) ile Maven projesi olarak açın.
3. Bağımlılıkların yüklenmesini bekleyin.
4. `src/main/java/com/bolubus/BoluBusApplication.java` dosyasını çalıştırın.
5. Tarayıcınızdan aşağıdaki adrese gidin:
   ```text
   http://localhost:8080/anasayfa
   ```
   *(Not: Proje ayarlarınıza göre port veya başlangıç yolu `application.properties` dosyasındaki tanımlara göre değişiklik gösterebilir.)*

---

## Katkıda Bulunanlar

- **Ayşe Sude Özdemir** — [@aysesudeozdemir-cell](https://github.com/aysesudeozdemir-cell)
- **Ravzagül Hüsna Erbil** — [@ravzagulhusnaerbil-eng](https://github.com/ravzagulhusnaerbil-eng)
