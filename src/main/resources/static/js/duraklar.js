const $ = id => document.getElementById(id);
let konum = [40.7345, 31.6068];   // Varsayılan: Bolu Merkez Durak
let duraklar = [], seciliNo = null, filtre = 0, harita = null, katman = null;

const uzaklik = m => m < 1000 ? m + ' m' : (m / 1000).toFixed(1) + ' km';
const renk = dk => dk <= 15 ? 'kirmizi' : dk <= 30 ? 'turuncu' : 'gri';

async function yukle(sigdir) {
    try {
        const cevap = await fetch(`/duraklar/api?lat=${konum[0]}&lng=${konum[1]}`);
        if (!cevap.ok) throw new Error(cevap.status);
        duraklar = await cevap.json();
        listeCiz();
        if (seciliNo) detayCiz(sigdir);
    } catch (e) {
        $('durum').textContent = 'Duraklar alınamadı. Uygulamanın çalıştığını kontrol edip sayfayı yenileyin.';
    }
}

function listeCiz() {
    const gorunen = duraklar.filter(d => !filtre || d.mesafe <= filtre);
    $('liste').innerHTML = gorunen.map(d => `
        <button type="button" class="kart ${d.no === seciliNo ? 'secili' : ''}" data-no="${d.no}">
            <span class="satir"><strong>${d.ad}</strong>
                <span>${uzaklik(d.mesafe)} • ~${d.yurumeDk} dk yürüme</span></span>
            ${d.konum}<br>
            ${d.hatlar.map(h => `<span class="cip">Hat ${h}</span>`).join('')}
        </button>`).join('') || 'Bu mesafede durak yok. Daha geniş bir mesafe seçin.';
}

function detayCiz(sigdir) {
    const durak = duraklar.find(d => d.no === seciliNo);
    if (!durak) return;
    $('duzen').classList.add('acik');
    $('baslik').textContent = durak.ad + ' - Geçen Hatlar';
    $('gelenler').innerHTML = durak.gelisler.map(g => `
        <article class="kart">
            <div class="satir"><strong><span class="hat">Hat ${g.hat}</span> - ${g.hatAdi}</strong></div>
            <div class="satir" style="margin-top:6px;"><span>Güzergah: ${g.yon}</span></div>
            <div class="satir" style="margin-top:4px; color:#475569; font-size:12.5px;"><span>${g.durum}</span></div>
        </article>`).join('');
    haritaCiz(durak, sigdir);
}

function ikon(html, boyut, capa) {
    return L.divIcon({ className: '', html, iconSize: boyut, iconAnchor: capa });
}

function haritaCiz(durak, sigdir) {
    if (!harita) {
        harita = L.map('harita').setView(konum, 15);
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            attribution: '&copy; OpenStreetMap katkıda bulunanlar'
        }).addTo(harita);
        katman = L.layerGroup().addTo(harita);

        harita.on('click', async e => {
            konum = [e.latlng.lat, e.latlng.lng];
            $('durum').textContent = 'Haritadan seçilen konuma göre mesafeler güncellendi.';
            await yukle(false);
        });
    }
    katman.clearLayers();
    const hedef = [durak.lat, durak.lng];

    L.marker(konum, { icon: ikon('<span class="nokta" style="background:#1d74e8"></span>', [16, 16], [8, 8]) })
        .bindTooltip('Bulunduğunuz Yer (Konum)').addTo(katman);
    L.polyline([konum, hedef], { color: '#1d74e8', weight: 4, dashArray: '8 8' }).addTo(katman);

    duraklar.forEach(d => {
        const secili = d.no === durak.no;
        const b = secili ? 32 : 20;
        const pin = `<span class="pin" style="background:${secili ? '#d32027' : '#60788f'}"></span>`;
        const isaret = L.marker([d.lat, d.lng], { icon: ikon(pin, [b, b], [b / 2, b]), zIndexOffset: secili ? 500 : 0 })
            .bindTooltip(secili ? `${d.ad} (${uzaklik(d.mesafe)})` : d.ad, { permanent: secili, direction: 'right' })
            .on('click', () => sec(d.no))
            .addTo(katman);
        if (secili) isaret.openTooltip();
    });

    setTimeout(() => {
        harita.invalidateSize();
        if (!sigdir) return;
        if (durak.mesafe > 5000) harita.setView(hedef, 15);
        else harita.fitBounds([konum, hedef], { padding: [90, 90], maxZoom: 16 });
    }, 150);
}

function sec(no) {
    seciliNo = no;
    listeCiz();
    detayCiz(true);
}

$('liste').addEventListener('click', e => {
    const kart = e.target.closest('.kart');
    if (kart) sec(Number(kart.dataset.no));
});

document.querySelectorAll('.filtre').forEach(dugme => dugme.addEventListener('click', () => {
    document.querySelectorAll('.filtre').forEach(d => d.classList.toggle('aktif', d === dugme));
    filtre = Number(dugme.dataset.m);
    listeCiz();
}));

document.querySelectorAll('.hizli-btn').forEach(btn => btn.addEventListener('click', async () => {
    konum = [Number(btn.dataset.lat), Number(btn.dataset.lng)];
    $('durum').textContent = `Konum: ${btn.dataset.ad} olarak ayarlandı.`;
    await yukle(true);
}));

$('kapat').addEventListener('click', () => {
    $('duzen').classList.remove('acik');
    seciliNo = null;
    listeCiz();
});

$('konum').addEventListener('click', () => {
    if (!navigator.geolocation) {
        $('durum').textContent = 'Tarayıcınız konum özelliğini desteklemiyor.';
        return;
    }
    $('durum').textContent = 'Konum alınıyor...';
    navigator.geolocation.getCurrentPosition(async p => {
        const adayKonum = [p.coords.latitude, p.coords.longitude];
        // Bolu merkezine 35 km'den uzaksa (masaüstü PC IP konumu farklı il gösteriyorsa) uyar ve Bolu Merkez'i koru
        const boluFark = Math.hypot((adayKonum[0] - 40.7345) * 111, (adayKonum[1] - 31.6068) * 84);
        if (boluFark > 35) {
            konum = [40.7345, 31.6068];
            await yukle(true);
            $('durum').textContent = 'Tarayıcı konumunuzu Bolu dışında algıladı; Bolu Merkez kullanılıyor. Haritadan nokta seçebilirsiniz.';
        } else {
            konum = adayKonum;
            await yukle(true);
            $('durum').textContent = 'Konumunuz güncellendi.';
        }
    }, () => {
        $('durum').textContent = 'Tarayıcı konum izni alınamadı. Bolu Merkez konumu kullanılıyor.';
    }, { enableHighAccuracy: true, timeout: 10000 });
});

yukle(false);