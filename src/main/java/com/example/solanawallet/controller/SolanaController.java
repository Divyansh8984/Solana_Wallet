package com.example.solanawallet.controller;

import com.example.solanawallet.service.SolanaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/solana")
public class SolanaController {

    @Autowired
    private SolanaService solanaService;

    @PostMapping("/balance")
    public String getBalance(@RequestBody Map<String, String> request) {
        return solanaService.getBalance(request.get("address"));
    }

    @PostMapping("/send")
    public String sendSolana(@RequestBody Map<String, String> request) {
        try {
            String fromKey = request.get("privateKey");
            String toAddr = request.get("toAddress");
            double amt = Double.parseDouble(request.get("amount"));
            return solanaService.sendSolana(fromKey, toAddr, amt);
        } catch (Exception e) {
            return "Input Error: " + e.getMessage();
        }
    }
}