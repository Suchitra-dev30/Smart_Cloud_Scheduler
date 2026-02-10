package com.cloudsim.scheduling.db;

import com.cloudsim.scheduling.model.TaskRecord;
import java.sql.*;
import java.util.*;

public class TaskDao {

    public List<TaskRecord> fetchTasks() throws Exception {

        List<TaskRecord> tasks = new ArrayList<>();

        String sql =
            "SELECT task_id, length_mi, cpu, memory, deadline, priority, reliability " +
            "FROM tasks ORDER BY task_id ASC";

        Connection con = DBConnection.getConnection();
        PreparedStatement ps = con.prepareStatement(sql);
        ResultSet rs = ps.executeQuery();

        while (rs.next()) {
            TaskRecord t = new TaskRecord();
            t.taskId = rs.getInt("task_id");
            t.lengthMi = rs.getLong("length_mi");
            t.cpu = rs.getInt("cpu");
            t.memory = rs.getInt("memory");
            t.deadline = rs.getInt("deadline");
            t.priority = rs.getInt("priority");
            t.reliability = rs.getDouble("reliability");
            tasks.add(t);
        }

        con.close();
        return tasks;
    }
}
