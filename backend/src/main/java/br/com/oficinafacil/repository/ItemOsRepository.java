package br.com.oficinafacil.repository;

import br.com.oficinafacil.domain.ItemOs;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ItemOsRepository extends JpaRepository<ItemOs, UUID> {

    List<ItemOs> findByOsIdOrderByDescricaoAsc(UUID osId);

    void deleteByOsId(UUID osId);
}