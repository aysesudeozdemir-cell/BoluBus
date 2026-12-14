package com.bolubus.controller;

import com.bolubus.model.Durak;
import com.bolubus.service.BoluDurakService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class DurakController {

    private final BoluDurakService durakService;

    public DurakController(BoluDurakService durakService) {
        this.durakService = durakService;
    }

    @GetMapping("/duraklar")
    public String sayfa() {
        return "duraklar";
    }

    @GetMapping("/duraklar/api")
    @ResponseBody
    public List<Durak> yakin(@RequestParam("lat") double lat, @RequestParam("lng") double lng) {
        return durakService.yakinDuraklar(lat, lng);
    }
}