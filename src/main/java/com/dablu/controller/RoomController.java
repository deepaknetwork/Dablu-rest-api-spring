package com.dablu.controller;

import java.util.Map;

import org.apache.catalina.connector.Response;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.context.SecurityContextHolder;

import com.dablu.dto.Expence;
import com.dablu.dto.Name;
import com.dablu.dto.SettlementRequest;
import com.dablu.model.Room;
import com.dablu.service.RoomService;
import java.util.List;
import java.util.ArrayList;


@RestController
@RequestMapping("/rooms")
public class RoomController {
    RoomService roomService;

    RoomController(RoomService roomService) {
        this.roomService = roomService;

    }

    @PostMapping("/")
    public ResponseEntity<?> createRoom(@RequestBody Name name) {
        try {
            Long roomId = roomService.createRoom(name.name());
            return roomId != null ? ResponseEntity.status(Response.SC_CREATED).body(Map.of("roomId", roomId))
                    : ResponseEntity.status(Response.SC_BAD_REQUEST).body("Room creation failed");
        } catch (Exception e) {
            return ResponseEntity.status(Response.SC_INTERNAL_SERVER_ERROR)
                    .body("An error occurred: " + e.getMessage());
        }

    }

    @PostMapping("/{roomId}/join")
    public ResponseEntity<?> joinRoom(@PathVariable Long roomId) {
        try {
            Room room = roomService.findById(roomId);
            if (room == null) {
                return ResponseEntity.status(HttpStatusCode.valueOf(404))
                        .body(Map.of("error", "Room not found"));
            }
            if (room.getUsers()
                    .contains((Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal())) {
                return ResponseEntity.status(HttpStatusCode.valueOf(400))
                        .body(Map.of("error", "User already in room"));
            }
            roomService.joinRoom(roomId);

            return ResponseEntity.status(HttpStatusCode.valueOf(200))
                    .body(Map.of("message", "Joined room successfully"));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Error joining room"));
        }
    }

    @PostMapping("/{roomId}/expense")
    public ResponseEntity<?> addExpense(@PathVariable Long roomId, @RequestBody Expence expence) {
        try {
            Room room = roomService.findById(roomId);
            if (room == null) {
                return ResponseEntity.status(HttpStatusCode.valueOf(404))
                        .body(Map.of("error", "Room not found"));
            }
            if (!room.getUsers()
                    .contains((Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal())) {
                return ResponseEntity.status(HttpStatusCode.valueOf(400))
                        .body(Map.of("error", "User not present in the room"));
            }
            Room updatedRoom=roomService.addExpense(roomId, expence);
            return ResponseEntity.status(HttpStatusCode.valueOf(200))
                    .body(updatedRoom);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Error adding expense"));
        }

    @GetMapping("/")
    public ResponseEntity<?> getAllRooms() {
        try {
            List<Room> rooms = roomService.getAllRoomsForUser();
            return ResponseEntity.status(HttpStatusCode.valueOf(200)).body(rooms);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Error fetching rooms"));
        }
    }

    
    @PostMapping("/settle/{roomId}")
    public ResponseEntity<?> settleRoom(@PathVariable Long roomId,
                                        @RequestBody SettlementRequest request) {
        try {
            Room updatedRoom = roomService.settleRoom(roomId, request);
            return ResponseEntity.ok(updatedRoom);
        }
         catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Failed to settle room"));
        }
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<?> getRoomDetails(@PathVariable Long roomId) {
        try {
            Room room = roomService.findById(roomId);
            if (room == null) {
                return ResponseEntity.status(HttpStatusCode.valueOf(404))
                        .body(Map.of("error", "Room not found"));
            }
            if (!room.getUsers()
                    .contains((Long) SecurityContextHolder.getContext().getAuthentication().getPrincipal())) {
                return ResponseEntity.status(HttpStatusCode.valueOf(400))
                        .body(Map.of("error", "User not present in the room"));
            }
            return ResponseEntity.status(HttpStatusCode.valueOf(200))
                    .body(room);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Error fetching room details"));
        }
    }

    @DeleteMapping("/{roomId} ")
    public ResponseEntity<?> deleteRoom(@PathVariable Long roomId) {
        try {
            Room room = roomService.findById(roomId);
            if (room == null) {
                return ResponseEntity.status(HttpStatusCode.valueOf(404))
                        .body(Map.of("error", "Room not found"));
            }
            
            return roomService.deleteRoom(roomId)?ResponseEntity.status(HttpStatusCode.valueOf(200))
                    .body(Map.of("message", "Room deleted successfully")):ResponseEntity.status(HttpStatusCode.valueOf(403))
                    .body(Map.of("message", "Only admin can delete the room"));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatusCode.valueOf(500))
                    .body(Map.of("error", "Error deleting room"));
        }
    }

}
