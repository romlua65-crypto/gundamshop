package poly.edu.service;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import poly.edu.entity.Account;
import poly.edu.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;

    public List<Account> findAll() {
        return accountRepository.findAll();
    }

    public List<Account> findAll(Sort sort) {
        return accountRepository.findAll(sort);
    }

    public Optional<Account> findById(Integer id) {
        return accountRepository.findById(id);
    }

    public Account save(Account entity) {
        return accountRepository.save(entity);
    }

    public void deleteById(Integer id) {
        accountRepository.deleteById(id);
    }

    public long count() {
        return accountRepository.count();
    }

    public Optional<Account> findByUsername(String username) {
        return accountRepository.findByUsername(username);
    }
}
