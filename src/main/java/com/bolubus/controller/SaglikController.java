package com.bolubus.controller;

import com.bolubus.model.SaglikKurumu;
import com.bolubus.service.BoluSaglikService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class SaglikController {

    // Tarayıcı önbelleği yüzünden eski js/css kalmasın diye her çalıştırmada
    // değişir
    private static final long SURUM = System.currentTimeMillis();

    private final BoluSaglikService service;

    public SaglikController(BoluSaglikService service) {
        this.service = service;
    }

    @GetMapping("/saglik")
    public String saglik(Model model) {
        model.addAttribute("kurumlar", service.getTumKurumlar());
        model.addAttribute("eczaneDurum", service.getEczaneDurumMetni());
        model.addAttribute("eczaneCanli", service.isEczaneCanli());
        model.addAttribute("surum", SURUM);
        return "saglik";
    }

    // Test/kontrol için: http://localhost:8080/saglik/api/nobetci
    @GetMapping("/saglik/api/nobetci")
    @ResponseBody
    public Map<String, Object> nobetci() {
        List<SaglikKurumu> liste = service.getNobetciEczaneler();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("canli", service.isEczaneCanli());
        m.put("durum", service.getEczaneDurumMetni());
        m.put("adet", liste.size());
        m.put("eczaneler", liste);
        return m;
    }
}