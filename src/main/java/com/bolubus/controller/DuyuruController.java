package com.bolubus.controller;

import com.bolubus.service.BoluDuyuruService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class DuyuruController {

    private final BoluDuyuruService duyuruService;

    public DuyuruController(BoluDuyuruService duyuruService) {
        this.duyuruService = duyuruService;
    }

    @GetMapping("/duyurular")
    public String sayfa() {
        return "duyurular";
    }

    @GetMapping("/duyurular/api")
    @ResponseBody
    public BoluDuyuruService.Veri veri() {
        return duyuruService.getVeri();
    }
}