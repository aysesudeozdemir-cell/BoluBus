const map = L.map('map').setView([40.7356, 31.6082], 13);
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '© OpenStreetMap'
}).addTo(map);

let activeLayers = [];
let globalRotalar = [];

function haritayiTemizle() {
    activeLayers.forEach(l => map.removeLayer(l));
    activeLayers = [];
}

async function ara() {
    const baslangic = document.getElementById('baslangic').value;
    const varis = document.getElementById('varis').value;
    const sonuclarDiv = document.getElementById('sonuclar');

    if (!baslangic || !varis || baslangic === varis) {
        sonuclarDiv.innerHTML = `<div class="bos-mesaj">⚠️ Başlangıç ve varış durağı aynı olamaz.</div>`;
        return;
    }

    sonuclarDiv.innerHTML = `<div class="bos-mesaj">⏳ Rota hesaplanıyor...</div>`;
    haritayiTemizle();

    try {
        const res = await fetch(`/guzergah/api/ara?baslangic=${encodeURIComponent(baslangic)}&varis=${encodeURIComponent(varis)}`);
        globalRotalar = await res.json();

        if (!globalRotalar || globalRotalar.length === 0) {
            sonuclarDiv.innerHTML = `<div class="bos-mesaj">😔 Bu iki durak arasında uygun otobüs hattı bulunamadı.</div>`;
            return;
        }

        sonuclarDiv.innerHTML = '';
        globalRotalar.forEach((r, idx) => {
            const card = document.createElement('div');
            card.className = 'rota-karti' + (idx === 0 ? ' secili' : '');
            card.onclick = () => rotayiSec(idx);

            const isYuru = r.id === 'YÜRÜ';
            const renk = isYuru ? '#2563eb' : (r.id.includes('->') ? '#ea580c' : '#16a34a');
            const badgeStyle = `background-color: ${renk}`;

            let adimlarHtml = '';
            if (r.duraklar && r.duraklar.length > 0) {
                adimlarHtml = `<ul class="adim-listesi">` +
                    r.duraklar.map(d => `<li>${d.ad}</li>`).join('') +
                    `</ul>`;
            }

            card.innerHTML = `
                <div class="rota-ust">
                    <span class="hat-rozet" style="${badgeStyle}">${r.id}</span>
                    <span class="rota-tip">${r.hatAdi}</span>
                    <span class="rota-sure">~${r.sureDk} dk</span>
                </div>
                <div class="rota-bilgi">
                    ${r.aktarma} ${r.enHizli ? '• ⭐ En Hızlı Seçenek' : ''}
                </div>
                ${adimlarHtml}
            `;
            sonuclarDiv.appendChild(card);
        });

        rotayiSec(0);
    } catch (err) {
        sonuclarDiv.innerHTML = `<div class="bos-mesaj">❌ Rota hesaplanırken bir hata oluştu.</div>`;
    }
}

async function rotayiSec(index) {
    document.querySelectorAll('.rota-karti').forEach((el, i) => {
        el.classList.toggle('secili', i === index);
    });

    const r = globalRotalar[index];
    if (!r || !r.duraklar || r.duraklar.length === 0) return;

    haritayiTemizle();

    const noktalar = r.duraklar.map(k => [k.lat, k.lng]);
    const isYuru = r.id === 'YÜRÜ';
    const renk = isYuru ? '#2563eb' : (r.id.includes('->') ? '#ea580c' : '#16a34a');

    noktalar.forEach((pt, idx) => {
        const k = r.duraklar[idx];
        const isIlk = idx === 0;
        const isSon = idx === noktalar.length - 1;

        const marker = L.circleMarker(pt, {
            radius: (isIlk || isSon) ? 8 : 5,
            fillColor: isIlk ? '#16a34a' : (isSon ? '#dc2626' : renk),
            color: '#ffffff',
            weight: 2,
            fillOpacity: 1
        }).addTo(map);

        marker.bindPopup(`<b>${k.ad}</b><br>${isIlk ? '🟢 Başlangıç' : (isSon ? '🔴 Varış' : 'Ara Durak')}`);
        activeLayers.push(marker);
    });

    let cizgiKoordinatlari = noktalar;
    try {
        const coordsStr = noktalar.map(p => `${p[1]},${p[0]}`).join(';');
        const profile = isYuru ? 'foot' : 'driving';
        const osrmUrl = `https://router.project-osrm.org/route/v1/${profile}/${coordsStr}?overview=full&geometries=geojson`;
        const osrmRes = await fetch(osrmUrl);
        const osrmData = await osrmRes.json();

        if (osrmData.routes && osrmData.routes.length > 0) {
            cizgiKoordinatlari = osrmData.routes[0].geometry.coordinates.map(c => [c[1], c[0]]);
        }
    } catch (e) { }

    const polyline = L.polyline(cizgiKoordinatlari, {
        color: renk,
        weight: 5,
        opacity: 0.85,
        dashArray: isYuru ? '8, 8' : null
    }).addTo(map);

    activeLayers.push(polyline);
    map.fitBounds(polyline.getBounds(), { padding: [40, 40] });
}

function duraklariDegistir() {
    const b = document.getElementById('baslangic');
    const v = document.getElementById('varis');
    const temp = b.value;
    b.value = v.value;
    v.value = temp;
    ara();
}

window.addEventListener('DOMContentLoaded', () => {
    setTimeout(() => map.invalidateSize(), 200);
    ara();
});