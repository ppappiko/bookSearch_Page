import { createApp } from 'vue';
import App from './App.vue';
import router from './router'; // 만든 라우터 가져오기

const app = createApp(App);

app.use(router); // 앱에 라우터 적용
app.mount('#app');

// src/main.js 에 추가하면 편합니다
import axios from 'axios';

axios.defaults.baseURL = 'http://localhost:8080';
// 이제부터는 axios.get('/api/libraries') 처럼 짧게 쓸 수 있습니다.
