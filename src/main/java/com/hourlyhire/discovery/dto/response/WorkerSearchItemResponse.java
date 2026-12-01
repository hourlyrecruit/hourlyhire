
package com.hourlyhire.discovery.dto.response;

import java.util.List;

public class WorkerSearchItemResponse {

    private Long workerId;

    private String bio;

    private String profilePhotoUrl;

    private Double averageRating;

    private Long totalReviews;

    private List<String> skills;

    private List<String> serviceAreas;

    public WorkerSearchItemResponse() {
    }

    public WorkerSearchItemResponse(
            Long workerId,
            String bio,
            String profilePhotoUrl,
            Double averageRating,
            Long totalReviews,
            List<String> skills,
            List<String> serviceAreas) {

        this.workerId = workerId;
        this.bio = bio;
        this.profilePhotoUrl = profilePhotoUrl;
        this.averageRating = averageRating;
        this.totalReviews = totalReviews;
        this.skills = skills;
        this.serviceAreas = serviceAreas;
    }

    public Long getWorkerId() {
        return workerId;
    }

    public void setWorkerId(Long workerId) {
        this.workerId = workerId;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getProfilePhotoUrl() {
        return profilePhotoUrl;
    }

    public void setProfilePhotoUrl(String profilePhotoUrl) {
        this.profilePhotoUrl = profilePhotoUrl;
    }

    public Double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(Double averageRating) {
        this.averageRating = averageRating;
    }

    public Long getTotalReviews() {
        return totalReviews;
    }

    public void setTotalReviews(Long totalReviews) {
        this.totalReviews = totalReviews;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getServiceAreas() {
        return serviceAreas;
    }

    public void setServiceAreas(List<String> serviceAreas) {
        this.serviceAreas = serviceAreas;
    }
}
