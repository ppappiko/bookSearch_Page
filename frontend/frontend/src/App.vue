<template>
  <nav>
    <router-link to="/">홈으로</router-link>
  </nav>

  <router-view />
</template>

<style>
/* 간단한 스타일 */
nav {
  padding: 20px;
  background-color: #f8f9fa;
  margin-bottom: 20px;
}
.router-link-active {
  font-weight: bold;
  color: #42b983;
}
</style>
