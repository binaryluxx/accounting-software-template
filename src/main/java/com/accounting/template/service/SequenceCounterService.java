package com.accounting.template.service;

import com.accounting.template.model.SequenceCounter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

@Service
public class SequenceCounterService {

    @Autowired
    private MongoTemplate mongoTemplate;

    public long nextValue(String counterId) {
        Query query = new Query(Criteria.where("_id").is(counterId));
        Update update = new Update().inc("seq", 1L);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);

        SequenceCounter counter = mongoTemplate.findAndModify(query, update, options, SequenceCounter.class);
        return counter != null && counter.getSeq() != null ? counter.getSeq() : 1L;
    }
}
