package br.edu.ifpe.ifpechatbot.database;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DBRepository extends JpaRepository<DBModel, UUID> {
}
