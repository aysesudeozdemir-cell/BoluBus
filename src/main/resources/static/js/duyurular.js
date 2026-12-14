const $ = id => document.getElementById(id);
const adlar = { acil: 'Acil / Uyarı', hava: 'Hava Durumu', sefer: 'Sefer Bilgisi', belediye: 'Belediye' };
let duyurular = [], kategori = '';

// Dış sitelerden gelen metinler HTML olarak çalışmasın
const kacis = s => String(s).replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);

function havaCiz(h) {
    if (!h) {
        $('hava').textContent = 'Hava verisine şu an ulaşılamıyor. Birazdan tekrar denenecek.';
        $('rozet').textContent = 'Bolu havası alınamadı';
        return;
    }
    $('rozet').textContent = `Bolu ${Math.round(h.sicaklik)}°C • ${h.aciklama}`;
    $('hava').innerHTML = `
        <h2>Bolu Hava Durumu</h2>
        <div class="grup"><span class="derece">${Math.round(h.sicaklik)}°C</span>
            <span><strong>${h.aciklama}</strong><br>Rüzgar: ${h.ruzgar} km/sa<br>
            En yüksek ${Math.round(h.enYuksek)}° • En düşük ${Math.round(h.enDusuk)}°</span></div>
        <div class="gunler">${h.gunler.map(g => `
            <div><strong>${new Date(g.tarih + 'T12:00').toLocaleDateString('tr-TR', { weekday: 'long' })}</strong><br>
            ${g.aciklama}<br>${Math.round(g.max)}° / ${Math.round(g.min)}°</div>`).join('')}</div>
        <p class="soluk">Güncelleme: ${h.saat} • Kaynak: Open-Meteo</p>`;
}

function listeCiz() {
    const aranan = $('ara').value.toLocaleLowerCase('tr');
    $('liste').innerHTML = duyurular
        .filter(d => !kategori || d.kategori === kategori)
        .filter(d => (d.baslik + ' ' + d.metin + ' ' + d.kaynak).toLocaleLowerCase('tr').includes(aranan))
        .map(d => `
            <article class="kart">
                <div class="ust"><span class="etiket ${d.onem}">${adlar[d.onem]}</span>
                    <span class="soluk">${kacis(d.tarih)} • ${kacis(d.kaynak)}</span></div>
                <h3>${kacis(d.baslik)}</h3>
                <p>${kacis(d.metin)}</p>
                ${d.link && d.link.startsWith('http')
                ? `<a href="${kacis(d.link)}" target="_blank" rel="noopener">Detayı aç</a>` : ''}
            </article>`).join('') || 'Bu seçime uyan duyuru yok.';
}

async function yukle() {
    let bekle = 300000;
    try {
        const cevap = await fetch('/duyurular/api');
        if (!cevap.ok) throw new Error(cevap.status);
        const veri = await cevap.json();
        if (veri.hazir) {
            duyurular = veri.duyurular;
            havaCiz(veri.hava);
            listeCiz();
        } else {
            bekle = 2000;   // sunucu ilk veriyi henüz çekiyor
        }
    } catch (e) {
        $('liste').textContent = 'Duyurular alınamadı. Uygulamanın çalıştığını kontrol edin.';
        bekle = 10000;
    }
    setTimeout(yukle, bekle);
}

document.querySelectorAll('.sekme').forEach(sekme => sekme.addEventListener('click', () => {
    document.querySelectorAll('.sekme').forEach(s => s.classList.toggle('aktif', s === sekme));
    kategori = sekme.dataset.k;
    listeCiz();
}));
$('ara').addEventListener('input', listeCiz);
yukle();