package com.bolubus.controller;

import com.bolubus.model.RotaOnerisi;
import com.bolubus.service.BoluRotaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class GuzergahController {

    private final BoluRotaService rotaService;

    public GuzergahController(BoluRotaService rotaService) {
        this.rotaService = rotaService;
    }

    @GetMapping("/guzergah")
    public String sayfa(Model model) {
        model.addAttribute("noktalar", rotaService.getNoktalar());
        return "guzergah";
    }

    @GetMapping("/guzergah/api/ara")
    @ResponseBody
    public List<RotaOnerisi> ara(@RequestParam("baslangic") String baslangic,
            @RequestParam("varis") String varis) {
        return rotaService.ara(baslangic, varis);
    }
}