package com.dablu.service;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import com.dablu.repository.UserRepository;
import com.dablu.model.Otp;
import com.dablu.model.User;
import com.dablu.repository.OtpRepository;
import java.util.Optional;
import java.util.Random;


@Service
public class UserService {
    private UserRepository userRepository;
    private SequenceGeneratorService sequenceGenerator;
    private OtpRepository otpRepository;
    UserService(UserRepository userRepository, SequenceGeneratorService sequenceGenerator, OtpRepository otpRepository) {   
        this.userRepository = userRepository;
        this.sequenceGenerator = sequenceGenerator;
        this.otpRepository = otpRepository;
    }

    public String generateOTP() {
    int otp = 100000 + new Random().nextInt(900000);
    return String.valueOf(otp);
}

    public void saveOtpForEmail(String email, String otp) {
        Otp otpEntity = new Otp(email, otp, LocalDateTime.now().plusMinutes(5)); // OTP valid for 5 mins
        otpRepository.save(otpEntity);
    }

    public boolean verifyOtp(String email, String otp) {
        Optional<Otp> opt = otpRepository.findByEmailAndOtp(email, otp);
        return opt.isPresent() && opt.get().getExpiryTime().isAfter(LocalDateTime.now());
    }

    public User createUser(User user) {
        user.setId(sequenceGenerator.getNextSequence("user"));
        user.setExternalWallet(new User.ExternalWallet()); // default wallet
        return userRepository.save(user);
    }

    public User findById(long id) {
        return userRepository.findById(id).orElse(null);
    }

}
