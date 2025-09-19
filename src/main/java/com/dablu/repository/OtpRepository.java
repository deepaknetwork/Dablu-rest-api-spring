package com.dablu.repository;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import com.dablu.model.Otp;
    
@Repository
public interface OtpRepository extends MongoRepository<Otp, String> {
   Optional<Otp> findByEmailAndOtp(String email, String otp);
}
