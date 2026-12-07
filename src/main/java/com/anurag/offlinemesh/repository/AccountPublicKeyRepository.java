    package com.anurag.offlinemesh.repository;

    import com.anurag.offlinemesh.entity.AccountPublicKey;
    import org.springframework.data.jpa.repository.JpaRepository;

    import java.util.Optional;

    public interface AccountPublicKeyRepository
            extends JpaRepository<AccountPublicKey, Long> {

        Optional<AccountPublicKey> findByAccount_Vpa(String vpa);

        boolean existsByAccount_Vpa(String vpa);
    }