package com.domain;

public class Item {
    private Integer item_id;
    private Integer owner_id;
    private String item_name;
    private String description;
    private Integer cost_per_day;
    private String status;
    private String created_at;
    public Integer getItem_id() { return item_id; }
    public void setItem_id(Integer N) { this.item_id = N; }
    public Integer getOwner_id() { return owner_id; }
    public void setOwner_id(Integer N) { this.owner_id = N; }
    public String getItem_name() { return item_name; }
    public void setItem_name(String N) { this.item_name = N; }
    public String getDescription() { return description; }
    public void setDescription(String N) { this.description = N; }
    public Integer getCost_per_day() { return cost_per_day; }
    public void setCost_per_day(Integer N) { this.cost_per_day = N; }
    public String getStatus() { return status; }
    public void setStatus(String N) { this.status = N; }
    public String getCreated_at() { return created_at; }
    public void setCreated_at(String N) { this.created_at = N; }
    public Item(Integer item_id, Integer owner_id, String item_name, String description, Integer cost_per_day, String status, String created_at) {
        setItem_id(item_id);
        setOwner_id(owner_id);
        setItem_name(item_name);
        setDescription(description);
        setCost_per_day(cost_per_day);
        setStatus(status);
        setCreated_at(created_at);
    }
}
