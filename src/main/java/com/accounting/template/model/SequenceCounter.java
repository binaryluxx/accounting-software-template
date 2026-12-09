package com.accounting.template.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "sequence_counter")
public class SequenceCounter {

    @Id
    private String id;

    @Field("seq")
    private Long seq;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getSeq() { return seq; }
    public void setSeq(Long seq) { this.seq = seq; }
}
