package com.example.smartsilence;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.List;

public class LocationFragment extends Fragment {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 101;

    private MapView mapView;
    private EditText etLocation;
    private Button btnAddGeofence;
    private DatabaseHelper db;
    private MyLocationNewOverlay myLocationOverlay;
    private RecyclerView rvLocations;
    private LocationAdapter locationAdapter;
    private final List<LocationItem> locationList = new ArrayList<>();
    private String email;

    // User-selected point (tap on map)
    private GeoPoint selectedPoint;
    private Marker selectedMarker;
    private MapEventsOverlay mapEventsOverlay;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_location, container, false);

        Configuration.getInstance().setUserAgentValue(requireContext().getPackageName());

        mapView = view.findViewById(R.id.mapView);
        etLocation = view.findViewById(R.id.et_location);
        btnAddGeofence = view.findViewById(R.id.btn_add_geofence);
        rvLocations = view.findViewById(R.id.rv_locations);
        db = new DatabaseHelper(requireContext());
        email = requireActivity()
                .getSharedPreferences("UserSession", android.content.Context.MODE_PRIVATE)
                .getString("email", "");

        // Setup RecyclerView
        rvLocations.setLayoutManager(new LinearLayoutManager(requireContext()));
        locationAdapter = new LocationAdapter();
        rvLocations.setAdapter(locationAdapter);

        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setTilesScaledToDpi(true);

        IMapController controller = mapView.getController();
        controller.setZoom(18.0);

        // Blue dot (live GPS)
        myLocationOverlay = new MyLocationNewOverlay(
                new GpsMyLocationProvider(requireContext()), mapView);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        mapView.getOverlays().add(myLocationOverlay);

        // Allow user to pick any point on the map to save (tap to select)
        mapEventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                setSelectedPoint(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                setSelectedPoint(p);
                return true;
            }
        });
        mapView.getOverlays().add(mapEventsOverlay);

        checkLocationPermission();
        loadSavedGeofences();
        loadLocationList();

        btnAddGeofence.setOnClickListener(v -> {
            // If user tapped on the map, use that point; otherwise fall back to current GPS location
            GeoPoint pointToSave = selectedPoint != null ? selectedPoint : myLocationOverlay.getMyLocation();
            if (pointToSave == null) {
                Toast.makeText(requireContext(), "Tap the map to choose a place (or wait for GPS)", Toast.LENGTH_SHORT).show();
                return;
            }

            String name = etLocation.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter a location name", Toast.LENGTH_SHORT).show();
                return;
            }

            db.insertGeofence(email, name, pointToSave.getLatitude(), pointToSave.getLongitude());

            etLocation.setText(""); // Clear input field
            selectedPoint = null;
            if (selectedMarker != null) {
                mapView.getOverlays().remove(selectedMarker);
                selectedMarker = null;
            }
            loadSavedGeofences();
            loadLocationList();
            Toast.makeText(requireContext(), "Location saved: " + name, Toast.LENGTH_SHORT).show();
            
            // Trigger immediate location check to see if we're near this location
            LocationMonitorHelper.triggerImmediateLocationCheck(requireContext());
        });

        return view;
    }

    private void setSelectedPoint(GeoPoint p) {
        selectedPoint = p;

        // Create/update a temporary marker so user knows what will be saved
        if (selectedMarker == null) {
            selectedMarker = new Marker(mapView);
            selectedMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            selectedMarker.setTitle("Selected location");
            selectedMarker.setInfoWindow(null);
            mapView.getOverlays().add(selectedMarker);
        }
        selectedMarker.setPosition(p);
        mapView.invalidate();

        Toast.makeText(requireContext(),
                String.format("Selected: %.5f, %.5f", p.getLatitude(), p.getLongitude()),
                Toast.LENGTH_SHORT).show();
    }

    // ================== PERMISSION ==================
    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE
            );
        }
    }

    // ================== MAP ==================

    private void addMarker(GeoPoint point, String title, int id) {
        Marker marker = new Marker(mapView);
        marker.setPosition(point);
        marker.setTitle(title);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        // Disable OSMDroid default speech bubble
        marker.setInfoWindow(null);

        marker.setOnMarkerClickListener((m, map) -> {
            new android.app.AlertDialog.Builder(requireContext())
                    .setTitle("Delete location")
                    .setMessage("Remove \"" + title + "\"?")
                    .setPositiveButton("Delete", (d, w) -> {
                        db.deleteGeofence(id);
                        handlePossibleLocationUnmuteAfterDelete();
                        loadSavedGeofences();
                        loadLocationList();
                        Toast.makeText(requireContext(), "Location removed", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });

        mapView.getOverlays().add(marker);
    }

    private void drawGeofenceCircle(GeoPoint center) {
        Polygon circle = new Polygon(mapView);
        circle.setPoints(Polygon.pointsAsCircle(center, 500));
        circle.setFillColor(0x221E90FF);
        circle.setStrokeColor(0xFF1E90FF);
        circle.setStrokeWidth(3f);
        mapView.getOverlays().add(circle);
    }

    private void loadSavedGeofences() {
        mapView.getOverlays().clear();
        mapView.getOverlays().add(myLocationOverlay);
        // Re-add tap listener overlay (clear() removes it)
        if (mapEventsOverlay != null) {
            mapView.getOverlays().add(mapEventsOverlay);
        }
        // Re-add current selection marker if user already picked a point
        if (selectedMarker != null) {
            mapView.getOverlays().add(selectedMarker);
        }

        Cursor c = db.getAllGeofences(email);
        if (c != null && c.moveToFirst()) {
            try {
                do {
                    int id = c.getInt(c.getColumnIndexOrThrow("id"));
                    double lat = c.getDouble(c.getColumnIndexOrThrow("latitude"));
                    double lon = c.getDouble(c.getColumnIndexOrThrow("longitude"));
                    String name = c.getString(c.getColumnIndexOrThrow("name"));

                    GeoPoint p = new GeoPoint(lat, lon);
                    addMarker(p, name, id);
                    drawGeofenceCircle(p);

                } while (c.moveToNext());
            } finally {
                c.close();
            }
        }

        mapView.invalidate();
    }

    private void loadLocationList() {
        locationList.clear();
        Cursor c = db.getAllGeofences(email);
        if (c != null && c.moveToFirst()) {
            try {
                do {
                    int id = c.getInt(c.getColumnIndexOrThrow("id"));
                    double lat = c.getDouble(c.getColumnIndexOrThrow("latitude"));
                    double lon = c.getDouble(c.getColumnIndexOrThrow("longitude"));
                    String name = c.getString(c.getColumnIndexOrThrow("name"));

                    locationList.add(new LocationItem(id, name, lat, lon));
                } while (c.moveToNext());
            } finally {
                c.close();
            }
        }
        locationAdapter.notifyDataSetChanged();
    }

    @Override
    public void onResume() {
        super.onResume();
        mapView.onResume();
        myLocationOverlay.enableMyLocation();
        loadSavedGeofences();
        loadLocationList();
    }

    // ================== RECYCLER VIEW ADAPTER ==================

    class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.LocationViewHolder> {
        @NonNull
        @Override
        public LocationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.location_item_card, parent, false);
            return new LocationViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull LocationViewHolder holder, int position) {
            LocationItem item = locationList.get(position);
            holder.tvName.setText(item.name);
            holder.tvCoords.setText(String.format("%.4f, %.4f", item.latitude, item.longitude));

            holder.btnDelete.setOnClickListener(v -> {
                new android.app.AlertDialog.Builder(requireContext())
                        .setTitle("Delete location")
                        .setMessage("Remove \"" + item.name + "\"?")
                        .setPositiveButton("Delete", (d, w) -> {
                            db.deleteGeofence(item.id);
                            handlePossibleLocationUnmuteAfterDelete();
                            loadSavedGeofences();
                            loadLocationList();
                            Toast.makeText(requireContext(), "Location removed", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });

            holder.itemView.setOnClickListener(v -> {
                // Center map on this location
                GeoPoint point = new GeoPoint(item.latitude, item.longitude);
                IMapController controller = mapView.getController();
                controller.setCenter(point);
                controller.animateTo(point);
            });
        }

        @Override
        public int getItemCount() {
            return locationList.size();
        }

        class LocationViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvCoords;
            com.google.android.material.button.MaterialButton btnDelete;

            LocationViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_location_name);
                tvCoords = itemView.findViewById(R.id.tv_location_coords);
                btnDelete = itemView.findViewById(R.id.btn_delete_location);
            }
        }
    }

    static class LocationItem {
        int id;
        String name;
        double latitude;
        double longitude;

        LocationItem(int id, String name, double latitude, double longitude) {
            this.id = id;
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        mapView.onPause();
        myLocationOverlay.disableMyLocation();
    }

    /**
     * If the device was muted due to location-based muting, deleting the active geofence
     * should unmute immediately and reset the "last_location_muted_state" flag.
     * Also triggers an immediate worker check to keep state consistent.
     */
    private void handlePossibleLocationUnmuteAfterDelete() {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        boolean wasMuted = prefs.getBoolean("last_location_muted_state", false);
        if (wasMuted) {
            Intent unmuteIntent = new Intent(requireContext(), UnsilentActivity.class);
            unmuteIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            requireContext().startActivity(unmuteIntent);
            prefs.edit().putBoolean("last_location_muted_state", false).apply();
        }

        // Force a quick re-evaluation (e.g., if user deletes one geofence but still has others)
        LocationMonitorHelper.triggerImmediateLocationCheck(requireContext());
    }
}
