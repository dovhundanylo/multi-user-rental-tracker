package com.domain;

public class Rental {
    private Integer rental_id;
    private Integer item_id;
    private Integer renter_id;
    private String start_time;
    private String end_time;
    private String returned_at;
    private String status;
    public Integer getRental_id() { return rental_id; }
    public void setRental_id(Integer N) { this.rental_id = N; }
    public Integer getItem_id() { return item_id; }
    public void setItem_id(Integer N) { this.item_id = N; }
    public Integer getRenter_id() { return renter_id; }
    public void setRenter_id(Integer N) { this.renter_id = N; }
    public String getStart_time() { return start_time; }
    public void setStart_time(String N) { this.start_time = N; }
    public String getEnd_time() { return end_time; }
    public void setEnd_time(String N) { this.end_time = N; }
    public String getReturned_at() { return returned_at; }
    public void setReturned_at(String N) { this.returned_at = N; }
    public String getStatus() { return status; }
    public void setStatus(String N) { this.status = N; }
    public Rental(Integer rental_id, Integer item_id, Integer renter_id, String start_time, String end_time, String returned_at, String status) {
        setRental_id(rental_id);
        setItem_id(item_id);
        setRenter_id(renter_id);
        setStart_time(start_time);
        setEnd_time(end_time);
        setReturned_at(returned_at);
        setStatus(status);
    }
}
