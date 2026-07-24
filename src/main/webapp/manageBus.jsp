<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="repository.BusRepository, org.bson.Document, java.util.List" %>
<%
    BusRepository repository = new BusRepository();
    List<Document> buses = repository.getAllBuses();
    List<Document> schedules = repository.getAllSchedules();
    
    String activeTab = request.getParameter("tab");
    if(activeTab == null) activeTab = "buses"; // Default Tab

    // For Schedule Editing
    String editScheduleId = request.getParameter("editScheduleId");
    Document editSchedDoc = null;
    String editStopsFormatted = "";
    String selectedBusId = "";
    
    if (editScheduleId != null && !editScheduleId.trim().isEmpty()) {
        activeTab = "schedules";
        editSchedDoc = repository.getScheduleById(editScheduleId);
        if (editSchedDoc != null) {
            selectedBusId = editSchedDoc.getString("busId");
            List<Document> stops = editSchedDoc.getList("routeStops", Document.class);
            if (stops != null && !stops.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < stops.size(); i++) {
                    Document stop = stops.get(i);
                    sb.append(stop.getString("stopName")).append(":").append(stop.get("distanceFromSource"));
                    if (i < stops.size() - 1) sb.append(", ");
                }
                editStopsFormatted = sb.toString();
            }
        }
    }
%>
<!DOCTYPE html>
<html>
<head>
    <title>Manage Buses & Schedules</title>
    <style>
        body { font-family: Arial, sans-serif; margin: 20px; background: #f4f4f9; }
        .card { background: #fff; padding: 20px; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); margin-bottom: 25px; }
        h1, h2 { margin-top: 0; color: #333; }
        
        /* Tab Navigation */
        .tab-buttons { margin-bottom: 20px; display: flex; gap: 10px; }
        .tab-btn { padding: 12px 24px; border: none; background: #e0e0e0; cursor: pointer; border-radius: 6px; font-weight: bold; font-size: 14px; }
        .tab-btn.active { background: #007bff; color: white; }
        .tab-content { display: none; }
        .tab-content.active { display: block; }
        
        .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 15px; }
        .form-group { margin-bottom: 10px; }
        label { display: block; font-weight: bold; margin-bottom: 4px; font-size: 14px; }
        input, select { width: 100%; padding: 8px; box-sizing: border-box; border: 1px solid #ccc; border-radius: 4px; }
        
        button.btn-submit { background: #28a745; color: white; padding: 10px 20px; border: none; border-radius: 4px; cursor: pointer; font-weight: bold; }
        button.edit-btn { background: #ffc107; border: none; padding: 6px 12px; border-radius: 4px; cursor: pointer; font-weight: bold; }
        button.delete-btn { background: #dc3545; color: white; border: none; padding: 6px 12px; border-radius: 4px; cursor: pointer; font-weight: bold; }
        
        table { width: 100%; border-collapse: collapse; margin-top: 15px; }
        th, td { border: 1px solid #ddd; padding: 10px; text-align: left; }
        th { background: #343a40; color: white; }
    </style>
    <script>
        function switchTab(tabName) {
            document.querySelectorAll('.tab-content').forEach(el => el.classList.remove('active'));
            document.querySelectorAll('.tab-btn').forEach(el => el.classList.remove('active'));
            document.getElementById(tabName + '-tab').classList.add('active');
            document.getElementById(tabName + '-btn').classList.add('active');
        }
    </script>
</head>
<body>

<h1>Bus Fleet & Schedule Management System</h1>

<!-- TAB BUTTONS -->
<div class="tab-buttons">
    <button id="buses-btn" class="tab-btn <%= "buses".equals(activeTab) ? "active" : "" %>" onclick="switchTab('buses')">1. Manage Buses (`buses` Collection)</button>
    <button id="schedules-btn" class="tab-btn <%= "schedules".equals(activeTab) ? "active" : "" %>" onclick="switchTab('schedules')">2. Manage Schedules (`bus_schedule` Collection)</button>
</div>

<!-- ==================== TAB 1: BUSES MANAGEMENT ==================== -->
<div id="buses-tab" class="tab-content <%= "buses".equals(activeTab) ? "active" : "" %>">
    <div class="card">
        <h2>Add New Bus</h2>
        <form action="BusServlet" method="POST">
            <input type="hidden" name="action" value="saveBus"/>
            <div class="grid">
                <div class="form-group">
                    <label>Bus ID:</label>
                    <input type="text" name="busId" placeholder="e.g. BUS102" required/>
                </div>
                <div class="form-group">
                    <label>Bus Registration Number:</label>
                    <input type="text" name="busNumber" placeholder="e.g. TN72AB102" required/>
                </div>
                <div class="form-group">
                    <label>Bus Type:</label>
                    <select name="busType" required>
                        <option value="AC Ultra Deluxe">AC Ultra Deluxe</option>
                        <option value="Non-AC Sleeper">Non-AC Sleeper</option>
                        <option value="AC Sleeper Seater">AC Sleeper Seater</option>
                        <option value="Express Superfast">Express Superfast</option>
                    </select>
                </div>
            </div>
            <br>
            <button type="submit" class="btn-submit">Add Bus</button>
        </form>
    </div>

    <div class="card">
        <h2>Registered Buses (`buses` Collection)</h2>
        <table>
            <thead>
                <tr>
                    <th>Bus ID</th>
                    <th>Bus Number</th>
                    <th>Bus Type</th>
                    <th>Actions</th>
                </tr>
            </thead>
            <tbody>
                <% if (buses != null && !buses.isEmpty()) {
                    for (Document bus : buses) { %>
                <tr>
                    <td><b><%= bus.getString("busId") %></b></td>
                    <td><%= bus.getString("busNumber") %></td>
                    <td><%= bus.getString("busType") %></td>
                    <td>
                        <form action="BusServlet" method="POST" style="display:inline;">
                            <input type="hidden" name="action" value="deleteBus"/>
                            <input type="hidden" name="busId" value="<%= bus.getString("busId") %>"/>
                            <button type="submit" class="delete-btn" onclick="return confirm('Are you sure you want to delete this bus?')">Delete</button>
                        </form>
                    </td>
                </tr>
                <% } 
                } else { %>
                <tr>
                    <td colspan="4" style="text-align:center;">No buses found.</td>
                </tr>
                <% } %>
            </tbody>
        </table>
    </div>
</div>

<!-- ==================== TAB 2: SCHEDULES MANAGEMENT ==================== -->
<div id="schedules-tab" class="tab-content <%= "schedules".equals(activeTab) ? "active" : "" %>">
    <div class="card">
        <h2><%= (editSchedDoc != null) ? "Edit Schedule" : "Add New Schedule" %></h2>
        <form action="BusServlet" method="POST">
            <input type="hidden" name="action" value="saveSchedule"/>
            <div class="grid">
                <div class="form-group">
                    <label>Schedule ID:</label>
                    <input type="text" name="scheduleId" placeholder="e.g. SCH101" value="<%= (editSchedDoc != null) ? editSchedDoc.getString("scheduleId") : "" %>" <%= (editSchedDoc != null) ? "readonly style='background:#e9ecef;'" : "required" %>/>
                </div>
                <div class="form-group">
                    <label>Select Bus (From `buses` Collection):</label>
                    <select name="busId" required>
                        <option value="">-- Select Bus --</option>
                        <% for (Document bus : buses) { 
                            String bId = bus.getString("busId");
                            String bNum = bus.getString("busNumber");
                            boolean selected = bId.equals(selectedBusId);
                        %>
                            <option value="<%= bId %>" <%= selected ? "selected" : "" %>>
                                <%= bId %> - <%= bNum %> (<%= bus.getString("busType") %>)
                            </option>
                        <% } %>
                    </select>
                </div>
                <div class="form-group">
                    <label>Start Location:</label>
                    <input type="text" name="startLocation" value="<%= (editSchedDoc != null) ? editSchedDoc.getString("startLocation") : "" %>" required/>
                </div>
                <div class="form-group">
                    <label>End Location:</label>
                    <input type="text" name="endLocation" value="<%= (editSchedDoc != null) ? editSchedDoc.getString("endLocation") : "" %>" required/>
                </div>
                <div class="form-group">
                    <label>Departure Time (HH:mm):</label>
                    <input type="text" name="departureTime" value="<%= (editSchedDoc != null) ? editSchedDoc.getString("departureTime") : "" %>" required/>
                </div>
                <div class="form-group">
                    <label>Arrival Time (HH:mm):</label>
                    <input type="text" name="arrivalTime" value="<%= (editSchedDoc != null) ? editSchedDoc.getString("arrivalTime") : "" %>" required/>
                </div>
                <div class="form-group">
                    <label>Total Distance (km):</label>
                    <input type="number" step="0.1" name="totalDistance" value="<%= (editSchedDoc != null && editSchedDoc.get("totalDistance") != null) ? editSchedDoc.get("totalDistance") : "" %>" required/>
                </div>
                <div class="form-group">
                    <label>Route Stops (Format: Stop:Distance, Stop:Distance):</label>
                    <input type="text" name="routeStops" placeholder="Tuty:0, Vallanadu:32, Tvl:50" value="<%= editStopsFormatted %>" required/>
                </div>
            </div>
            <br>
            <button type="submit" class="btn-submit"><%= (editSchedDoc != null) ? "Update Schedule" : "Create Schedule" %></button>
            <% if(editSchedDoc != null) { %>
                <a href="manageBus.jsp?tab=schedules"><button type="button" style="background:#6c757d; color:white; border:none; padding:10px 15px; border-radius:4px;">Cancel</button></a>
            <% } %>
        </form>
    </div>

    <div class="card">
        <h2>Active Bus Schedules (`bus_schedule` Collection)</h2>
        <table>
            <thead>
                <tr>
                    <th>Schedule ID</th>
                    <th>Bus ID</th>
                    <th>Route</th>
                    <th>Timings</th>
                    <th>Distance</th>
                    <th>Actions</th>
                </tr>
            </thead>
            <tbody>
                <% if (schedules != null && !schedules.isEmpty()) {
                    for (Document sched : schedules) { %>
                <tr>
                    <td><b><%= sched.getString("scheduleId") %></b></td>
                    <td><%= sched.getString("busId") %></td>
                    <td><%= sched.getString("startLocation") %> ➔ <%= sched.getString("endLocation") %></td>
                    <td><%= sched.getString("departureTime") %> - <%= sched.getString("arrivalTime") %></td>
                    <td><%= sched.get("totalDistance") %> km</td>
                    <td>
                        <a href="manageBus.jsp?editScheduleId=<%= sched.getString("scheduleId") %>">
                            <button type="button" class="edit-btn">Edit</button>
                        </a>
                        <form action="BusServlet" method="POST" style="display:inline;">
                            <input type="hidden" name="action" value="deleteSchedule"/>
                            <input type="hidden" name="scheduleId" value="<%= sched.getString("scheduleId") %>"/>
                            <button type="submit" class="delete-btn" onclick="return confirm('Delete this schedule?')">Delete</button>
                        </form>
                    </td>
                </tr>
                <% } 
                } else { %>
                <tr>
                    <td colspan="6" style="text-align:center;">No schedules found.</td>
                </tr>
                <% } %>
            </tbody>
        </table>
    </div>
</div>

</body>
</html>