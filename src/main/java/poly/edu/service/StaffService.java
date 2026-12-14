package poly.edu.service;

import java.util.List;
import poly.edu.entity.Staff;
import poly.edu.repository.StaffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffService {

    private final StaffRepository staffRepository;

    public List<Staff> findByActiveTrue() {
        return staffRepository.findByActiveTrue();
    }
}
