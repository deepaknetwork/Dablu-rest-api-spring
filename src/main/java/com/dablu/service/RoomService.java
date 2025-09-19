package com.dablu.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;

import org.apache.catalina.connector.Response;
import org.checkerframework.checker.units.qual.s;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;

import com.dablu.dto.Expence;
import com.dablu.dto.SettlementRequest;
import com.dablu.dto.UserShare;
import com.dablu.model.Room;
import com.dablu.model.User;
import com.dablu.repository.RoomRepository;
import com.dablu.service.SequenceGeneratorService;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

public class RoomService {
    private SequenceGeneratorService sequenceGenerator;
    private RoomRepository roomRepository;
    private UserService userService;
    private ExternalWalletService externalWalletService;

    RoomService(RoomRepository roomRepository, SequenceGeneratorService sequenceGenerator, UserService userService,
            ExternalWalletService externalWalletService) {
        this.roomRepository = roomRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.userService = userService;
        this.externalWalletService = externalWalletService;
    }

    public Room findById(Long id) {
        return roomRepository.findById(id).orElse(null);
    }

    public Long createRoom(String name) {
        Long adminId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<Long> users = new ArrayList<>();
        users.add(adminId);

        List<List<Double>> bill = new ArrayList<>();
        bill.add(new ArrayList<>(List.of(0.0)));

        Room room = new Room(name, adminId, users, bill);
        room.setId(sequenceGenerator.getNextSequence("room"));
        roomRepository.save(room);
        return room.getId();
    }

    public void joinRoom(Long id) {
        Long userId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Room room = findById(userId);
        room.getUsers().add(userId);

        int n = room.getUsers().size();
        for (List<Double> row : room.getBill()) {
            row.add(0.0);
        }

        List<Double> newRow = new ArrayList<>(Collections.nCopies(n, 0.0));
        room.getBill().add(newRow);
        roomRepository.save(room);
    }

    public Room addExpense(Long roomId, Expence expense) {
        Long createdById = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Room room = roomRepository.findById(roomId).orElse(null);
        Long spentById = expense.spentBy();
        User spentByUser = userService.findById(spentById);
        User createdByUser = userService.findById(createdById);
        String createdByName = createdByUser.getUsername();
        String spentByName = spentByUser.getUsername();
        int hIndex = room.getUsers().indexOf(spentById);
        int n = expense.users().size();
        double remainingAmount = expense.amount();

        // Prepare history entry
        Map<String, Object> hElement = new HashMap<>();
        hElement.put("isExpense", true);
        hElement.put("spentUserId", spentById);
        hElement.put("spentUserName", spentByName);
        hElement.put("createdByUserId", createdById);
        hElement.put("createdByName", createdByName);
        hElement.put("amount", expense.amount());
        hElement.put("description", expense.description());
        hElement.put("date", expense.date());
        hElement.put("time", expense.time());

        List<Map<String, Object>> hUsers = new ArrayList<>();

        // First pass: apply fixed shares
        int zeroShareCount = 0;
        for (UserShare u : expense.users()) {
            if (u.share() != 0) {
                int sIndex = room.getUsers().indexOf(u.userId());
                if (sIndex == hIndex) {
                    remainingAmount -= u.share();
                    hUsers.add(Map.of("userId", u.userId(), "share", u.share()));
                    continue;
                }
                room.getBill().get(sIndex).set(hIndex,
                        Math.round((room.getBill().get(sIndex).get(hIndex) + u.share()) * 100) / 100.0);
                hUsers.add(Map.of("userId", u.userId(), "share", u.share()));
                remainingAmount -= u.share();
            } else {
                zeroShareCount++;
            }
        }

        // Second pass: split remaining among zero-share users
        double avgShare = zeroShareCount > 0 ? Math.round((remainingAmount / zeroShareCount) * 100) / 100.0 : 0;
        for (UserShare u : expense.users()) {
            if (u.share() == 0) {
                int sIndex = room.getUsers().indexOf(u.userId());
                if (sIndex == hIndex) {
                    hUsers.add(Map.of("userId", u.userId(), "share", avgShare));
                    continue;
                }
                room.getBill().get(sIndex).set(hIndex,
                        Math.round((room.getBill().get(sIndex).get(hIndex) + avgShare) * 100) / 100.0);
                hUsers.add(Map.of("userId", u.userId(), "share", avgShare));
            }
        }
        hElement.put("users", hUsers);
        hElement.put("bill", room.getBill());
        room.getHistory().add(hElement);
        return roomRepository.save(room);
    }

    public List<Room> getAllRoomsForUser() {
        Long userId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return roomRepository.findByUsersContaining(userId);
    }

    // settlement logic
    public Room settleRoom(Long roomId, SettlementRequest request) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        long now = System.currentTimeMillis();

        // Check recent settlement
        for (int i = room.getHistory().size() - 2; i >= 0; i--) {
            Map<String, Object> hist = room.getHistory().get(i);
            if (!(Boolean) hist.get("isExpense")) {
                long historyTime = (Long) hist.getOrDefault("timestamp",
                        LocalDateTime.parse(hist.get("date") + "T" + hist.get("time"))
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                if (now - historyTime < 5000) {
                    throw new RuntimeException("Recent settlement already completed");
                }
                break;
            }
        }

        if (room.getBill() == null ||
                room.getBill().stream().allMatch(row -> row.stream().allMatch(amount -> amount == 0))) {
            throw new RuntimeException("No debts to settle");
        }

        if (Boolean.TRUE.equals(room.getIsSettling())) {
            throw new RuntimeException("Settlement already in progress");
        }

        room.setIsSettling(true);
        roomRepository.save(room);
        Long settledById = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String settledByName = userService.findById(settledById).getUsername();

        long settlementTimestamp = System.currentTimeMillis();
        LocalDate currentDate = LocalDate.now();
        LocalTime currentTime = LocalTime.now();

        Map<String, Object> hElement = new HashMap<>();
        hElement.put("isExpense", false);
        hElement.put("paidUserId", request.adminId());
        hElement.put("settledByUserId", request.settledBy());
        hElement.put("settledByName", settledByName);
        hElement.put("amount", 0);
        hElement.put("description", "Settlement completed");
        hElement.put("date", currentDate.toString());
        hElement.put("time", currentTime.toString());
        hElement.put("timestamp", settlementTimestamp);
        hElement.put("users", new ArrayList<>());
        hElement.put("bill", request.payerList().stream().map(payer -> {
            Map<String, Object> m = new HashMap<>();
            m.put("senderId", payer.senderId());
            m.put("sender", payer.sender());
            m.put("receiverId", payer.receiverId());
            m.put("receiver", payer.receiver());
            m.put("amount", payer.amount());
            m.put("isReceived", false);
            return m;
        }).toList());

        room.getHistory().add(hElement);

        // Reset bill and clear lists
        room.setBill(room.getBill().stream()
                .map(row -> row.stream().map(v -> 0.0).toList())
                .toList());

        room.setPayerList(new ArrayList<>());
        room.setReceivedPayments(new ArrayList<>());
        room.setIsSettling(false);

        roomRepository.save(room);

        // Send to external wallets (async call)
        externalWalletService.sendExpensesToExternalWallets(room, request.payerList());

        return room;
    }

    public Boolean deleteRoom(Long roomId) {
        long adminId = (Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new NoSuchElementException("Room not found"));
        if (adminId != room.getAdminId()) {
            return false;
        }

        boolean hasPendingDebts = room.getBill() != null &&
                room.getBill().stream()
                        .anyMatch(row -> row.stream().anyMatch(amount -> amount > 0));

        if (hasPendingDebts) {
            throw new IllegalArgumentException(
                    "Cannot delete room with pending settlements. Please settle all debts first.");
        }

        roomRepository.delete(room);

        return true;
    }
}
