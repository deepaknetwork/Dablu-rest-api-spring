package com.dablu.repository;
import com.dablu.model.Room;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
    
@Repository
public interface RoomRepository extends MongoRepository<Room, String> {
    Optional<Room> findById(Long id);

    List<Room> findByUsersContaining(Long userId);
    
}
