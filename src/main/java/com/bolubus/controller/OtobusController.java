package com.bolubus.controller;

import com.bolubus.model.Guzergah;
import com.bolubus.model.Guzergah.DurakNoktasi;
import com.bolubus.service.BoluOtobusService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Controller
public class OtobusController {

    private final BoluOtobusService otobusService;

    public OtobusController(BoluOtobusService otobusService) {
        this.otobusService = otobusService;
    }

    @GetMapping("/otobusler")
    public String otobuslerSayfasi(Model model) {
        model.addAttribute("hatlar", otobusService.getHatlar());
        return "otobusler";
    }

    @GetMapping("/api/otobusler/hat/{hatKodu}")
    @ResponseBody
    public ResponseEntity<?> hatDetay(
            @PathVariable String hatKodu,
            @RequestParam(defaultValue = "gidis") String yon) {

        Guzergah hat = otobusService.hatBul(hatKodu);
        if (hat == null) {
            return ResponseEntity.notFound().build();
        }

        List<DurakNoktasi> durakListesi = new ArrayList<>(hat.getDuraklar());
        if ("donus".equalsIgnoreCase(yon)) {
            Collections.reverse(durakListesi);
        }

        Map<String, Object> sonuc = new LinkedHashMap<>();
        sonuc.put("hatKodu", hat.getHatKodu());
        sonuc.put("hatAdi", hat.getHatAdi());
        sonuc.put("kategori", hat.getKategori());
        sonuc.put("ozetRota", hat.getOzetRota());
        sonuc.put("calismaSaatleri", hat.getCalismaSaatleri());
        sonuc.put("notlar", hat.getNotlar());
        sonuc.put("haftaIciSaatler", hat.getHaftaIciSaatler());
        sonuc.put("haftaSonuSaatler", hat.getHaftaSonuSaatler());
        sonuc.put("duraklar", durakListesi);

        return ResponseEntity.ok(sonuc);
    }

    @GetMapping("/api/otobusler/en-yakin")
    @ResponseBody
    public Map<String, String> enYakinHat(
            @RequestParam("lat") double lat,
            @RequestParam("lon") double lon) {

        String hatKodu = otobusService.enYakinHatKodu(lat, lon);
        return Map.of("hatKodu", hatKodu != null ? hatKodu : "");
    }
}