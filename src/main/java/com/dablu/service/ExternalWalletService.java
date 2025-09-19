package com.dablu.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.dablu.repository.UserRepository;

import org.springframework.http.*;
import java.util.*;
import java.util.stream.Collectors;
import com.dablu.model.Room;
import com.dablu.dto.SettlementRequest; 
import com.dablu.model.User;

@Service
public class ExternalWalletService {

    private final UserRepository userRepository;

    public ExternalWalletService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public void sendExpensesToExternalWallets(Room room, List<SettlementRequest.Payer> payerList) {
        try {
            List<Long> allRoomUsers = room.getUsers();
            int lastSettlementIndex = -1;

            for (int i = room.getHistory().size() - 2; i >= 0; i--) {
                Map<String, Object> hist = room.getHistory().get(i);
                if (!(Boolean) hist.get("isExpense")) {
                    lastSettlementIndex = i;
                    break;
                }
            }

            for (Long userId : allRoomUsers) {
                try {
                    User user = userRepository.findById(userId).orElse(null);
                    if (user == null || user.getExternalWallet() == null ||
                        user.getExternalWallet().getEndpoint() == null ||
                        user.getExternalWallet().getApiKey() == null) {
                        continue;
                    }

                    if (Boolean.FALSE.equals(user.getExternalWallet().getSyncEnabled())) {
                        System.out.printf("ℹ️ Skipping sync for user %d - disabled%n", userId);
                        continue;
                    }

                    List<Map<String, Object>> userSpecificExpenses = new ArrayList<>();

                    int startIndex = lastSettlementIndex + 1;
                    int endIndex = room.getHistory().size() - 1;

                    for (int i = startIndex; i < endIndex; i++) {
                        Map<String, Object> historyItem = room.getHistory().get(i);
                        if ((Boolean) historyItem.get("isExpense")) {
                            List<Map<String, Object>> usersInHistory = (List<Map<String, Object>>) historyItem.get("users");

                            usersInHistory.stream()
                                    .filter(expenseUser -> userId.equals(Long.valueOf(expenseUser.get("userId").toString())))
                                    .forEach(expenseUser -> {
                                        Double share = Double.valueOf(expenseUser.get("share").toString());
                                        if (share > 0) {
                                            userSpecificExpenses.add(Map.of(
                                                    "purpose", historyItem.get("description"),
                                                    "amount", share,
                                                    "date", historyItem.get("date"),
                                                    "time", historyItem.get("time")
                                            ));
                                        }
                                    });
                        }
                    }

                    if (!userSpecificExpenses.isEmpty()) {
                        sendToExternalWallet(user.getExternalWallet(), userSpecificExpenses);
                        System.out.printf("✅ Sent %d expenses to external wallet for user %d%n",
                                userSpecificExpenses.size(), userId);
                    } else {
                        System.out.printf("ℹ️ No expenses to send for user %d%n", userId);
                    }

                } catch (Exception userError) {
                    System.err.printf("❌ Error for user %d: %s%n", userId, userError.getMessage());
                }
            }

        } catch (Exception e) {
            System.err.println("❌ Error in sendExpensesToExternalWallets: " + e.getMessage());
        }
    }

    private void sendToExternalWallet(User.ExternalWallet walletConfig, List<Map<String, Object>> expenses) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-API-Key", walletConfig.getApiKey());

            HttpEntity<List<Map<String, Object>>> request = new HttpEntity<>(expenses, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    walletConfig.getEndpoint(),
                    HttpMethod.POST,
                    request,
                    String.class
            );

            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new RuntimeException("External wallet API returned: " + response.getStatusCode());
            }

            System.out.println("✅ External wallet API response: " + response.getBody());

        } catch (Exception e) {
            System.err.println("❌ Error sending to external wallet: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}

