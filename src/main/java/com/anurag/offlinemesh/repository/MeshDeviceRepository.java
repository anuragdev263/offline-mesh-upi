                package com.anurag.offlinemesh.repository;

                import com.anurag.offlinemesh.entity.MeshDevice;
                import org.springframework.data.jpa.repository.JpaRepository;

                import java.util.Optional;

                public interface MeshDeviceRepository
                        extends JpaRepository<MeshDevice, Long> {

                    Optional<MeshDevice> findByDeviceCode(String deviceCode);

                    boolean existsByDeviceCode(String deviceCode);
                }