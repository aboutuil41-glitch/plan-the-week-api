package com.plantheweek.recipes;

import java.util.List;

import org.springframework.data.repository.Repository;

/** Read-only on purpose: users cannot create or change tags. */
interface TagRepository extends Repository<Tag, Long> {

	List<Tag> findAllByOrderById();
}
