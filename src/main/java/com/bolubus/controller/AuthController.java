package com.bolubus.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    @GetMapping({ "/", "/giris", "/misafir-giris", "/cikis" })
    public String direktAnasayfa() {
        return "redirect:/anasayfa";
    }

    @GetMapping("/anasayfa")
    public String anasayfa() {
        return "anasayfa";
    }
}