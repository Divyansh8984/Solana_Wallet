package com.example.solanawallet.service;

import okhttp3.*;
import org.bitcoinj.core.Base58;
import org.json.JSONArray;
import org.json.JSONObject;
import org.p2p.solanaj.core.Account;
import org.p2p.solanaj.core.PublicKey;
import org.p2p.solanaj.core.Transaction;
import org.p2p.solanaj.programs.SystemProgram;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
public class SolanaService {

    private final String RPC_URL = "https://api.devnet.solana.com";
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    public String sendSolana(String privateKeyBase58, String toAddress, double amount) {
        try {
            // 1. Get Latest Blockhash manually
            String latestBlockhash = fetchLatestBlockhashManually();

            // 2. Prepare Transaction
            byte[] decodedKey = Base58.decode(privateKeyBase58);
            Account sender = new Account(decodedKey);

            Transaction transaction = new Transaction();
            transaction.addInstruction(
                    SystemProgram.transfer(
                            sender.getPublicKey(),
                            new PublicKey(toAddress),
                            (long) (amount * 1_000_000_000L)
                    )
            );

            transaction.setRecentBlockHash(latestBlockhash);
            transaction.sign(sender);

            // 3. Manual JSON-RPC Call to send transaction (Bypassing faulty library method)
            byte[] serializedTx = transaction.serialize();
            String encodedTx = Base64.getEncoder().encodeToString(serializedTx);

            return sendRawTransactionManually(encodedTx);

        } catch (Exception e) {
            e.printStackTrace();
            return "Final Error: " + e.getMessage();
        }
    }

    private String fetchLatestBlockhashManually() throws Exception {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"getLatestBlockhash\",\"params\":[{\"commitment\":\"finalized\"}]}";
        return executeRpc(json).getJSONObject("result").getJSONObject("value").getString("blockhash");
    }

    private String sendRawTransactionManually(String encodedTx) throws Exception {
        JSONArray params = new JSONArray();
        params.put(encodedTx);
        params.put(new JSONObject().put("encoding", "base64"));

        JSONObject requestBody = new JSONObject();
        requestBody.put("jsonrpc", "2.0");
        requestBody.put("id", 1);
        requestBody.put("method", "sendTransaction");
        requestBody.put("params", params);

        JSONObject response = executeRpc(requestBody.toString());
        if (response.has("error")) {
            return "RPC Error: " + response.getJSONObject("error").getString("message");
        }
        return response.getString("result"); // This is the signature
    }

    private JSONObject executeRpc(String json) throws Exception {
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request request = new Request.Builder().url(RPC_URL).post(body).build();
        try (Response response = httpClient.newCall(request).execute()) {
            return new JSONObject(response.body().string());
        }
    }

    public String getBalance(String address) {
        try {
            String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"getBalance\",\"params\":[\"" + address + "\"]}";
            JSONObject resp = executeRpc(json);
            long balance = resp.getJSONObject("result").getLong("value");
            return String.valueOf(balance / 1_000_000_000.0);
        } catch (Exception e) {
            return "Balance Error: " + e.getMessage();
        }
    }
}