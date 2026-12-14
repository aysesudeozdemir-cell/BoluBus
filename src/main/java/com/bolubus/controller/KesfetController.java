package com.bolubus.controller;

import com.bolubus.model.Mekan;
import com.bolubus.service.BoluKesfetService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class KesfetController {

    // Tarayıcı önbelleği yüzünden eski js kalmasın diye her çalıştırmada değişir
    private static final long SURUM = System.currentTimeMillis();

    private final BoluKesfetService service;

    public KesfetController(BoluKesfetService service) {
        this.service = service;
    }

    @GetMapping("/kesfet")
    public String kesfet(Model model) {
        model.addAttribute("mekanlar", service.getTumMekanlar());
        model.addAttribute("etkinlikDurum", service.getEtkinlikDurumMetni());
        model.addAttribute("etkinlikCanli", service.isEtkinlikCanli());
        model.addAttribute("surum", SURUM);
        return "kesfet";
    }

    // Kontrol için: http://localhost:8080/kesfet/api/etkinlikler
    @GetMapping("/kesfet/api/etkinlikler")
    @ResponseBody
    public Map<String, Object> etkinlikler() {
        List<Mekan> liste = service.getEtkinlikler();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("canli", service.isEtkinlikCanli());
        m.put("durum", service.getEtkinlikDurumMetni());
        m.put("adet", liste.size());
        m.put("etkinlikler", liste);
        return m;
    }

    // JavaScript, Thymeleaf'ten ve static klasöründen bağımsız olarak buradan
    // sunulur.
    @GetMapping("/kesfet.js")
    public ResponseEntity<String> js() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/javascript;charset=UTF-8"))
                .cacheControl(CacheControl.noStore())
                .body(JS);
    }

    private static final String JS = """
            (function () {
              'use strict';

              var FAV_ANAHTAR = 'bolubus_kesfet_favoriler';
              var BOLU_MERKEZ = [40.7360, 31.6061];
              var LEAFLET_KAYNAKLARI = [
                {
                  js: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.js',
                  css: 'https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/leaflet.css'
                },
                {
                  js: 'https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.js',
                  css: 'https://cdn.jsdelivr.net/npm/leaflet@1.9.4/dist/leaflet.css'
                },
                {
                  js: 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js',
                  css: 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'
                }
              ];
              var IKON = { TARIHI: '🏛️', YEME: '🍽️', ETKINLIK: '📅', DOGA: '🌲' };
              var RENK = { TARIHI: '#b45309', YEME: '#d97706', ETKINLIK: '#7c3aed', DOGA: '#16a34a' };
              var KAT_AD = { TARIHI: 'Tarihi & Kültür', YEME: 'Yeme-İçme', ETKINLIK: 'Etkinlik', DOGA: 'Doğa & Park' };
              var FILTRE_KAT = { tarihi: 'TARIHI', yeme: 'YEME', etkinlik: 'ETKINLIK', doga: 'DOGA' };

              function $(id) { return document.getElementById(id); }

              var sayfa = $('sayfa');
              if (!sayfa) { return; }

              var liste = $('liste');
              var bosMesaj = $('bosMesaj');
              var sayac = $('sayac');
              var toastEl = $('toast');
              var kartlar = Array.prototype.slice.call(document.querySelectorAll('.kart'));
              var filtreBtnler = Array.prototype.slice.call(document.querySelectorAll('.filtre'));

              var dBaslik = $('dBaslik'), dHero = $('dHero'), dHeroImg = $('dHeroImg');
              var dHeroEmoji = $('dHeroEmoji'), dHeroUst = $('dHeroUst'), dHeroAlt = $('dHeroAlt');
              var dEtiketler = $('dEtiketler'), dAciklama = $('dAciklama');
              var dSaatSatir = $('dSaatSatir'), dSaatEtiket = $('dSaatEtiket'), dSaat = $('dSaat');
              var dUcretSatir = $('dUcretSatir'), dUcret = $('dUcret');
              var dUlasimSatir = $('dUlasimSatir'), dUlasim = $('dUlasim');
              var dAdresSatir = $('dAdresSatir'), dAdres = $('dAdres');
              var dTelSatir = $('dTelSatir'), dTel = $('dTel');
              var dLinkSatir = $('dLinkSatir'), dLink = $('dLink');
              var dYaklasik = $('dYaklasik'), dRotaBilgi = $('dRotaBilgi');
              var btnKonum = $('btnKonum'), btnRota = $('btnRota'), btnFav = $('btnFav');
              var lnkGoogle = $('lnkGoogle'), btnKapat = $('btnKapat'), btnTekrar = $('btnTekrar');
              var haritaDiv = $('harita'), haritaMesaj = $('haritaMesaj');

              var mekanlar = {};
              var secili = null;
              var aktifFiltre = 'tumu';
              var konum = null;
              var toastZaman = null;

              var harita = null;
              var isaretciler = {};
              var benIsaretci = null;
              var benDaire = null;
              var rotaKatmani = null;
              var leafletSozu = null;

              // ------------------------------------------------------------ yardimcilar

              function kacis(s) {
                return String(s).replace(/[&<>"']/g, function (c) {
                  return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
                });
              }

              function sayi(n) {
                return n.toLocaleString('tr-TR', { maximumFractionDigits: 1 });
              }

              function mesafeYaz(km) {
                return km < 1 ? Math.round(km * 1000) + ' m' : sayi(km) + ' km';
              }

              function sureYaz(dk) {
                dk = Math.round(dk);
                if (dk < 60) { return dk + ' dk'; }
                return Math.floor(dk / 60) + ' sa ' + (dk % 60) + ' dk';
              }

              function mesafeKm(lat1, lng1, lat2, lng2) {
                var R = 6371;
                var dLat = (lat2 - lat1) * Math.PI / 180;
                var dLng = (lng2 - lng1) * Math.PI / 180;
                var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                  Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
                  Math.sin(dLng / 2) * Math.sin(dLng / 2);
                return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
              }

              function sayiCoz(v) {
                return parseFloat(String(v).replace(',', '.'));
              }

              function toast(metin, sinif) {
                clearTimeout(toastZaman);
                if (!metin) { toastEl.className = 'toast gizli'; return; }
                toastEl.textContent = metin;
                toastEl.className = 'toast' + (sinif ? ' ' + sinif : '');
                toastZaman = setTimeout(function () { toastEl.className = 'toast gizli'; }, 7000);
              }

              function bilgiYaz(el, metin, sinif) {
                el.textContent = metin || '';
                el.className = 'bilgi' + (sinif ? ' ' + sinif : '');
                el.classList.toggle('gizli', !metin);
              }

              // ------------------------------------------------------------ favoriler

              function favOku() {
                try {
                  var h = window.localStorage.getItem(FAV_ANAHTAR);
                  var a = h ? JSON.parse(h) : [];
                  return Array.isArray(a) ? a : [];
                } catch (e) {
                  return [];
                }
              }

              function favYaz(a) {
                try { window.localStorage.setItem(FAV_ANAHTAR, JSON.stringify(a)); } catch (e) { /* sessiz */ }
              }

              var favoriler = favOku();

              function favMi(id) { return favoriler.indexOf(id) > -1; }

              function favKartlariGuncelle() {
                kartlar.forEach(function (k) {
                  k.classList.toggle('favori', favMi(k.dataset.id));
                });
              }

              function favButonGuncelle() {
                if (!secili) { return; }
                btnFav.textContent = favMi(secili.id) ? '★ Favorilerden Çıkar' : '⭐ Favorilere Ekle';
              }

              function favToggle() {
                if (!secili) { return; }
                var i = favoriler.indexOf(secili.id);
                if (i > -1) { favoriler.splice(i, 1); } else { favoriler.push(secili.id); }
                favYaz(favoriler);
                favButonGuncelle();
                favKartlariGuncelle();
                if (aktifFiltre === 'favori') { filtrele('favori'); }
              }

              // ------------------------------------------------------------ veri ve filtre

              kartlar.forEach(function (k) {
                var d = k.dataset;
                mekanlar[d.id] = {
                  id: d.id,
                  kat: d.kat,
                  ad: d.ad || '',
                  ozet: d.ozet || '',
                  aciklama: d.aciklama || '',
                  adres: d.adres || '',
                  tel: d.tel || '',
                  saat: d.saat || '',
                  ucret: d.ucret || '',
                  ulasim: d.ulasim || '',
                  etiketler: d.etiketler || '',
                  link: d.link || '',
                  bolge: d.bolge || '',
                  durum: d.durum || '',
                  lat: sayiCoz(d.lat),
                  lng: sayiCoz(d.lng),
                  yaklasik: d.yaklasik === 'true',
                  km: null
                };
              });

              function filtrele(f) {
                aktifFiltre = f;
                filtreBtnler.forEach(function (b) {
                  b.classList.toggle('aktif', b.dataset.filtre === f);
                });
                var n = 0;
                kartlar.forEach(function (k) {
                  var d = mekanlar[k.dataset.id];
                  var goster = f === 'tumu' ||
                    (FILTRE_KAT[f] && FILTRE_KAT[f] === d.kat) ||
                    (f === 'favori' && favMi(d.id));
                  k.classList.toggle('gizli', !goster);
                  if (goster) { n++; }
                });
                sayac.textContent = n + ' kayıt';
                bosMesaj.classList.toggle('gizli', n > 0);
              }

              function mesafeleriGuncelle() {
                if (!konum) { return; }
                var sirali = kartlar.slice();
                sirali.forEach(function (k) {
                  var d = mekanlar[k.dataset.id];
                  d.km = mesafeKm(konum.lat, konum.lng, d.lat, d.lng);
                  var e = k.querySelector('.rz-mesafe');
                  if (e) { e.textContent = ' · ' + mesafeYaz(d.km); }
                });
                sirali.sort(function (a, b) {
                  return mekanlar[a.dataset.id].km - mekanlar[b.dataset.id].km;
                });
                sirali.forEach(function (k) { liste.insertBefore(k, bosMesaj); });
              }

              // ------------------------------------------------------------ detay paneli

              function satir(satirEl, degerEl, metin) {
                degerEl.textContent = metin || '';
                satirEl.classList.toggle('gizli', !metin);
              }

              function googleBag(d) {
                var hedef;
                if (d.yaklasik) {
                  var ad = d.kat === 'ETKINLIK' ? d.bolge : d.ad;
                  hedef = ad + ' ' + (d.adres || 'Bolu');
                } else {
                  hedef = d.lat + ',' + d.lng;
                }
                return 'https://www.google.com/maps/dir/?api=1&destination=' +
                  encodeURIComponent(hedef) + '&travelmode=driving';
              }

              function detayDoldur(d) {
                dBaslik.textContent = d.ad;

                dHero.className = 'hero hero-' + d.kat.toLowerCase();
                dHeroEmoji.textContent = IKON[d.kat] || '📍';
                dHeroUst.textContent = (IKON[d.kat] || '') + ' ' + (KAT_AD[d.kat] || '') +
                  (d.durum ? ' · ' + d.durum : '');
                dHeroAlt.textContent = d.bolge;
                dHeroAlt.classList.toggle('gizli', !d.bolge);

                dHeroImg.style.display = 'none';
                dHeroImg.onload = function () { dHeroImg.style.display = 'block'; };
                dHeroImg.onerror = function () { dHeroImg.style.display = 'none'; };
                dHeroImg.src = '/images/kesfet/' + encodeURIComponent(d.id) + '.jpg';

                dEtiketler.innerHTML = '';
                var sinifler = ['e1', 'e2', 'e3'];
                d.etiketler.split(',').forEach(function (t, i) {
                  t = t.trim();
                  if (!t) { return; }
                  var s = document.createElement('span');
                  s.className = 'etiket-chip ' + sinifler[i % 3];
                  s.textContent = t;
                  dEtiketler.appendChild(s);
                });

                dAciklama.textContent = d.aciklama;
                dAciklama.classList.toggle('gizli', !d.aciklama);

                dSaatEtiket.textContent = d.kat === 'ETKINLIK' ? 'Tarih & Saat:' : 'Ziyaret Saatleri:';
                satir(dSaatSatir, dSaat, d.saat);
                dUcretSatir.querySelector('b').textContent = d.kat === 'ETKINLIK' ? 'Bilet:' : 'Giriş Ücreti:';
                satir(dUcretSatir, dUcret, d.ucret);
                satir(dUlasimSatir, dUlasim, d.ulasim);
                satir(dAdresSatir, dAdres, d.adres);

                if (d.tel) {
                  dTel.textContent = d.tel;
                  dTel.href = 'tel:' + d.tel.replace(/[^0-9+]/g, '');
                }
                dTelSatir.classList.toggle('gizli', !d.tel);

                if (d.link) {
                  dLink.href = d.link;
                  dLink.textContent = d.kat === 'ETKINLIK' ? "Biletix'te aç ↗" : 'Bağlantıyı aç ↗';
                }
                dLinkSatir.classList.toggle('gizli', !d.link);

                dYaklasik.classList.toggle('gizli', !d.yaklasik);
                lnkGoogle.href = googleBag(d);

                bilgiYaz(dRotaBilgi, '', '');
                favButonGuncelle();
              }

              function panelAc() { sayfa.classList.add('acik'); }

              function kapat() {
                sayfa.classList.remove('acik');
                secili = null;
                kartlar.forEach(function (k) { k.classList.remove('secili'); });
                rotaTemizle();
                etiketGuncelle();
              }

              function kartSec(id) {
                var d = mekanlar[id];
                if (!d) { return; }
                secili = d;
                kartlar.forEach(function (k) {
                  k.classList.toggle('secili', k.dataset.id === id);
                });
                detayDoldur(d);
                panelAc();
                rotaTemizle();
                haritayiGoster(d);
              }

              // ------------------------------------------------------------ Leaflet yukleme

              function betikYukle(url, ms) {
                return new Promise(function (coz, red) {
                  var s = document.createElement('script');
                  var bitti = false;
                  var t = setTimeout(function () {
                    if (bitti) { return; }
                    bitti = true;
                    if (s.parentNode) { s.parentNode.removeChild(s); }
                    red(new Error('zaman aşımı'));
                  }, ms);
                  s.onload = function () {
                    if (bitti) { return; }
                    bitti = true; clearTimeout(t); coz();
                  };
                  s.onerror = function () {
                    if (bitti) { return; }
                    bitti = true; clearTimeout(t);
                    if (s.parentNode) { s.parentNode.removeChild(s); }
                    red(new Error('yüklenemedi'));
                  };
                  s.src = url;
                  document.head.appendChild(s);
                });
              }

              function stilYukle(url) {
                return new Promise(function (coz) {
                  var l = document.createElement('link');
                  var t = setTimeout(coz, 4000);
                  l.rel = 'stylesheet';
                  l.href = url;
                  l.onload = function () { clearTimeout(t); coz(); };
                  l.onerror = function () { clearTimeout(t); coz(); };
                  document.head.appendChild(l);
                });
              }

              function leafletHazirla() {
                if (window.L && window.L.map) { return Promise.resolve(); }
                if (leafletSozu) { return leafletSozu; }

                function dene(i) {
                  if (i >= LEAFLET_KAYNAKLARI.length) {
                    return Promise.reject(new Error('Leaflet yüklenemedi'));
                  }
                  var k = LEAFLET_KAYNAKLARI[i];
                  return betikYukle(k.js, 9000)
                    .then(function () {
                      if (!(window.L && window.L.map)) { throw new Error('L tanımsız'); }
                      return stilYukle(k.css);
                    })
                    .catch(function () { return dene(i + 1); });
                }

                leafletSozu = dene(0);
                leafletSozu.catch(function () { leafletSozu = null; });
                return leafletSozu;
              }

              // ------------------------------------------------------------ harita

              function pinIkon(d, sec) {
                var s = sec ? 44 : 32;
                return L.divIcon({
                  className: '',
                  html: '<div class="pin' + (sec ? ' sec' : '') + '" style="--r:' + RENK[d.kat] + '">' +
                    (IKON[d.kat] || '📍') + '</div>',
                  iconSize: [s, s],
                  iconAnchor: [s / 2, s / 2]
                });
              }

              function haritaOlustur() {
                if (harita || !(window.L && window.L.map)) { return; }
                harita = L.map('harita', { zoomControl: false }).setView(BOLU_MERKEZ, 13);
                L.control.zoom({ position: 'topright' }).addTo(harita);
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                  maxZoom: 19,
                  attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> katkıda bulunanlar'
                }).addTo(harita);

                var LocateKontrol = L.Control.extend({
                  options: { position: 'topright' },
                  onAdd: function () {
                    var div = L.DomUtil.create('div', 'leaflet-bar locate-ctl');
                    var a = L.DomUtil.create('a', '', div);
                    a.href = '#';
                    a.title = 'Konumumu bul';
                    a.innerHTML = '◎';
                    L.DomEvent.on(a, 'click', function (e) {
                      L.DomEvent.preventDefault(e);
                      L.DomEvent.stopPropagation(e);
                      konumAl(function () {
                        if (harita && konum && mesafeKm(konum.lat, konum.lng, BOLU_MERKEZ[0], BOLU_MERKEZ[1]) < 30) {
                          harita.setView([konum.lat, konum.lng], 15);
                        }
                      }, null);
                    });
                    return div;
                  }
                });
                new LocateKontrol().addTo(harita);

                Object.keys(mekanlar).forEach(function (id) {
                  var d = mekanlar[id];
                  var m = L.marker([d.lat, d.lng], { icon: pinIkon(d, false) }).addTo(harita);
                  m.on('click', function () { kartSec(id); });
                  isaretciler[id] = m;
                });

                if ('ResizeObserver' in window) {
                  new ResizeObserver(function () {
                    if (harita) { harita.invalidateSize(); }
                  }).observe(haritaDiv);
                }
              }

              function etiketGuncelle() {
                if (!harita) { return; }
                Object.keys(isaretciler).forEach(function (id) {
                  var m = isaretciler[id];
                  var d = mekanlar[id];
                  var sec = !!(secili && secili.id === id);
                  m.setIcon(pinIkon(d, sec));
                  m.setZIndexOffset(sec ? 1000 : 0);
                  m.unbindTooltip();
                  m.bindTooltip(kacis(d.ad), {
                    permanent: sec,
                    direction: 'right',
                    offset: [sec ? 24 : 18, 0],
                    className: 'nokta-etiket' + (sec ? ' secili' : '')
                  });
                });
              }

              function benIsaretle() {
                if (!harita || !konum) { return; }
                if (benIsaretci) { harita.removeLayer(benIsaretci); benIsaretci = null; }
                if (benDaire) { harita.removeLayer(benDaire); benDaire = null; }
                benIsaretci = L.marker([konum.lat, konum.lng], {
                  icon: L.divIcon({
                    className: '',
                    html: '<div class="ben-nokta"></div>',
                    iconSize: [20, 20],
                    iconAnchor: [10, 10]
                  }),
                  zIndexOffset: 900
                }).addTo(harita);
                benIsaretci.bindTooltip('Bulunduğunuz Yer', {
                  direction: 'bottom', offset: [0, 10], className: 'nokta-etiket'
                });
                if (konum.dogruluk > 0 && konum.dogruluk < 5000) {
                  benDaire = L.circle([konum.lat, konum.lng], {
                    radius: konum.dogruluk, color: '#2563eb', weight: 1, fillOpacity: 0.08
                  }).addTo(harita);
                }
              }

              function rotaTemizle() {
                if (harita && rotaKatmani) { harita.removeLayer(rotaKatmani); }
                rotaKatmani = null;
              }

              function haritaYenile(d) {
                if (!harita) { return; }
                harita.invalidateSize();
                if (d) { harita.setView([d.lat, d.lng], d.kat === 'DOGA' ? 13 : 16, { animate: false }); }
                [80, 250, 600].forEach(function (ms) {
                  setTimeout(function () { if (harita) { harita.invalidateSize(); } }, ms);
                });
              }

              function haritayiGoster(d) {
                haritaMesaj.classList.add('gizli');
                leafletHazirla().then(function () {
                  if (secili !== d) { return; }
                  haritaOlustur();
                  etiketGuncelle();
                  benIsaretle();
                  haritaYenile(d);
                }).catch(function () {
                  if (secili === d) { haritaMesaj.classList.remove('gizli'); }
                });
              }

              // ------------------------------------------------------------ konum ve rota

              function konumAl(basarili, basarisiz) {
                if (!navigator.geolocation) {
                  toast('Tarayıcınız konum özelliğini desteklemiyor.', 'hata');
                  if (basarisiz) { basarisiz(); }
                  return;
                }
                btnKonum.disabled = true;
                toast('Konum alınıyor… Tarayıcı izin isterse “İzin ver” seçeneğini işaretleyin.', '');

                navigator.geolocation.getCurrentPosition(function (p) {
                  btnKonum.disabled = false;
                  konum = { lat: p.coords.latitude, lng: p.coords.longitude, dogruluk: p.coords.accuracy || 0 };
                  mesafeleriGuncelle();
                  toast('Konumunuz alındı (±' + Math.round(konum.dogruluk) + ' m). Liste size yakınlığa göre sıralandı.', 'tamam');
                  leafletHazirla().then(function () {
                    haritaOlustur();
                    etiketGuncelle();
                    benIsaretle();
                  }).catch(function () { /* harita yoksa sorun degil */ });
                  if (basarili) { basarili(); }
                }, function (err) {
                  btnKonum.disabled = false;
                  var m = 'Konumunuz alınamadı.';
                  if (err && err.code === 1) {
                    m = 'Konum izni reddedildi. Adres çubuğundaki konum simgesinden izin verip tekrar deneyin.';
                  } else if (err && err.code === 2) {
                    m = 'Konumunuz belirlenemedi (konum servisi kapalı olabilir).';
                  } else if (err && err.code === 3) {
                    m = 'Konum alma zaman aşımına uğradı. Tekrar deneyin.';
                  }
                  toast(m, 'hata');
                  if (basarisiz) { basarisiz(); }
                }, { enableHighAccuracy: true, timeout: 12000, maximumAge: 60000 });
              }

              function rotaEtiketi(s) {
                return s.kusUcusu
                  ? 'Kuş uçuşu ≈ ' + sayi(s.km) + ' km'
                  : '🚗 ' + sureYaz(s.dk) + ' · ' + sayi(s.km) + ' km';
              }

              function rotaBilgiYaz(s) {
                if (s.kusUcusu) {
                  bilgiYaz(dRotaBilgi, "Yol rotası alınamadı. Kuş uçuşu mesafe ≈ " + sayi(s.km) +
                    " km. Ayrıntılı rota için “Google Haritalar'da aç” bağlantısını kullanabilirsiniz.", 'uyari');
                } else {
                  bilgiYaz(dRotaBilgi, rotaEtiketi(s) + ' (araçla)', 'tamam');
                }
              }

              function rotaCiz(hedef) {
                btnRota.disabled = true;
                bilgiYaz(dRotaBilgi, 'Rota hesaplanıyor…', '');

                var url = 'https://router.project-osrm.org/route/v1/driving/' +
                  konum.lng + ',' + konum.lat + ';' + hedef.lng + ',' + hedef.lat +
                  '?overview=full&geometries=geojson';
                var ctrl = ('AbortController' in window) ? new AbortController() : null;
                var zamanAsimi = setTimeout(function () { if (ctrl) { ctrl.abort(); } }, 10000);

                fetch(url, ctrl ? { signal: ctrl.signal } : {})
                  .then(function (r) {
                    if (!r.ok) { throw new Error('HTTP ' + r.status); }
                    return r.json();
                  })
                  .then(function (j) {
                    if (!j.routes || !j.routes.length) { throw new Error('rota yok'); }
                    var r = j.routes[0];
                    return {
                      noktalar: r.geometry.coordinates.map(function (c) { return [c[1], c[0]]; }),
                      km: r.distance / 1000,
                      dk: r.duration / 60,
                      kusUcusu: false
                    };
                  })
                  .catch(function () {
                    return {
                      noktalar: [[konum.lat, konum.lng], [hedef.lat, hedef.lng]],
                      km: mesafeKm(konum.lat, konum.lng, hedef.lat, hedef.lng),
                      dk: null,
                      kusUcusu: true
                    };
                  })
                  .then(function (s) {
                    clearTimeout(zamanAsimi);
                    if (secili !== hedef) { return null; }
                    rotaBilgiYaz(s);
                    return leafletHazirla().then(function () {
                      if (secili !== hedef) { return; }
                      haritaOlustur();
                      etiketGuncelle();
                      benIsaretle();
                      if (!harita) { return; }
                      harita.invalidateSize();
                      rotaTemizle();
                      rotaKatmani = L.polyline(s.noktalar, {
                        color: '#2563eb', weight: 5, opacity: 0.85,
                        dashArray: s.kusUcusu ? '8 8' : null
                      }).addTo(harita);
                      rotaKatmani.bindTooltip(rotaEtiketi(s), {
                        permanent: true, direction: 'center', className: 'rota-etiket'
                      });
                      var orta = s.noktalar[Math.floor(s.noktalar.length / 2)];
                      rotaKatmani.openTooltip(orta);
                      harita.fitBounds(rotaKatmani.getBounds(), { padding: [40, 40] });
                    }).catch(function () { /* harita yoksa yalnizca metin bilgisi gosterilir */ });
                  })
                  .then(function () { btnRota.disabled = false; },
                        function () { btnRota.disabled = false; });
              }

              function rotaOlustur() {
                if (!secili) { return; }
                var hedef = secili;
                if (!konum) {
                  konumAl(function () { rotaCiz(hedef); }, function () {
                    bilgiYaz(dRotaBilgi, "Konum alınamadığı için rota çizilemedi. “Google Haritalar'da aç” bağlantısı konumunuzu kendisi kullanır.", 'uyari');
                  });
                  return;
                }
                rotaCiz(hedef);
              }

              // ------------------------------------------------------------ olaylar

              filtreBtnler.forEach(function (b) {
                b.addEventListener('click', function () { filtrele(b.dataset.filtre); });
              });

              kartlar.forEach(function (k) {
                k.addEventListener('click', function () { kartSec(k.dataset.id); });
                k.addEventListener('keydown', function (e) {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    kartSec(k.dataset.id);
                  }
                });
              });

              btnKonum.addEventListener('click', function () { konumAl(null, null); });
              btnRota.addEventListener('click', rotaOlustur);
              btnFav.addEventListener('click', favToggle);
              btnKapat.addEventListener('click', kapat);
              btnTekrar.addEventListener('click', function () {
                leafletSozu = null;
                if (secili) { haritayiGoster(secili); }
              });

              document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape' && sayfa.classList.contains('acik')) { kapat(); }
              });

              window.addEventListener('resize', function () { if (harita) { harita.invalidateSize(); } });

              // Eski cagrilar icin guvenlik: global erisim
              window.kartSec = kartSec;
              window.filtrele = filtrele;

              // ------------------------------------------------------------ baslangic

              favKartlariGuncelle();
              filtrele('tumu');
              leafletHazirla().catch(function () { /* ilk tiklamada tekrar denenir */ });
            })();
            """;
}