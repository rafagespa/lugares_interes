<script setup>
import { onMounted, ref } from "vue";

const message = ref("Loading…");
const error = ref("");

onMounted(async () => {
  try {
    const response = await fetch("/api/hello");
    if (!response.ok) {
      throw new Error(`Request failed (${response.status})`);
    }
    const body = await response.json();
    message.value = body.message;
  } catch (err) {
    error.value = err instanceof Error ? err.message : "Could not reach the API";
    message.value = "";
  }
});
</script>

<template>
  <main>
    <p v-if="message">{{ message }}</p>
    <p v-if="error" class="error">{{ error }}</p>
  </main>
</template>

<style>
body {
  margin: 0;
  font-family: system-ui, sans-serif;
  background: #f6f7f9;
  color: #1a1a1a;
}

main {
  min-height: 100vh;
  display: grid;
  place-items: center;
}

p {
  font-size: 2rem;
  margin: 0;
}

.error {
  color: #9b1c1c;
  font-size: 1rem;
}
</style>
