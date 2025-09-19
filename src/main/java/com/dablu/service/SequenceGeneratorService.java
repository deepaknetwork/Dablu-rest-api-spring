package com.dablu.service;

import com.dablu.model.Counter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

    private final MongoOperations mongoOperations;
    public long getNextSequence(String collectionName) {
        long startValue;
        switch (collectionName) {
            case "user":
                startValue = 1001;
                break;
            case "room":
                startValue = 10001;
                break;
            default:
                startValue = 1;
        }
    
        // Try to find the counter
        Counter counter = mongoOperations.findOne(
                Query.query(Criteria.where("_id").is(collectionName)),
                Counter.class
        );
    
        if (counter == null) {
            // First time: create with start value
            counter = new Counter();
            counter.setId(collectionName);
            counter.setSeq(startValue);
            mongoOperations.save(counter);
            return startValue;
        }
    
        // Increment and return new value
        Counter updatedCounter = mongoOperations.findAndModify(
                Query.query(Criteria.where("_id").is(collectionName)),
                new Update().inc("seq", 1),
                FindAndModifyOptions.options().returnNew(true),
                Counter.class
        );
    
        return updatedCounter.getSeq();
    }
}
