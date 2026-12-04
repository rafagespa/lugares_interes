<script setup>
import { onBeforeUnmount, onMounted, watch } from "vue";
import L from "leaflet";
import "leaflet/dist/leaflet.css";

const props = defineProps({
  places: {
    type: Array,
    required: true,
  },
});

let map;
let markers;

function renderPlaces(places) {
  if (!map || !markers) return;
  markers.clearLayers();
  const bounds = [];
  for (const place of places) {
    const point = [place.latitud, place.longitud];
    bounds.push(point);
    const marker = L.circleMarker(point, {
      radius: 8,
      color: "#fff",
      weight: 3,
      fillColor: "#6269d9",
      fillOpacity: 1,
    });
    const popup = document.createElement("div");
    const title = document.createElement("strong");
    title.textContent = place.nombre;
    const description = document.createElement("p");
    description.textContent = place.descripcion;
    description.style.margin = "5px 0 0";
    const category = document.createElement("small");
    category.textContent = place.categoriaNombre;
    popup.append(title, description, category);
    marker.bindPopup(popup);
    markers.addLayer(marker);
  }
  if (bounds.length === 1) {
    map.setView(bounds[0], 13);
  } else if (bounds.length > 1) {
    map.fitBounds(bounds, { padding: [40, 40], maxZoom: 13 });
  } else {
    map.setView([39.4699, -0.3763], 6);
  }
}

onMounted(() => {
  map = L.map("places-map", { scrollWheelZoom: false });
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(map);
  markers = L.layerGroup().addTo(map);
  renderPlaces(props.places);
});

watch(() => props.places, renderPlaces, { deep: true });

onBeforeUnmount(() => {
  map?.remove();
  map = undefined;
  markers = undefined;
});
</script>

<template>
  <div class="map-shell">
    <div id="places-map" class="map-canvas" role="application" aria-label="Mapa de lugares"></div>
    <div class="map-caption"><strong>{{ places.length }}</strong>{{ places.length === 1 ? "lugar en el mapa" : "lugares en el mapa" }}</div>
  </div>
</template>
