package com.plantheweek.recipes.internal.repository;

import java.util.List;

import org.springframework.data.repository.Repository;

import com.plantheweek.recipes.internal.entity.Tag;

/** Read-only on purpose: users cannot create or change tags. */
public interface TagRepository extends Repository<Tag, Long> {

	List<Tag> findAllByOrderById();
}
