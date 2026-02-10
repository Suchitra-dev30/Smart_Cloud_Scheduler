package com.cloudsim.scheduling.model;

public class TaskMeta {
    public int memory;
    public int deadline;
    public int priority;
    public double reliability;

    public TaskMeta(int memory, int deadline, int priority, double reliability) {
        this.memory = memory;
        this.deadline = deadline;
        this.priority = priority;
        this.reliability = reliability;
    }
}
