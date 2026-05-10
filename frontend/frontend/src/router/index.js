import { createRouter, createWebHistory } from 'vue-router';
import MainView from '../views/MainView.vue';
import LibraryDetail from '../views/LibraryDetail.vue';
import BookDetail from '../views/BookDetail.vue';

const routes = [
  {
    path: '/',
    name: 'Main',
    component: MainView,
  },
  {
    // 도서관 코드를 파라미터로 받는 상세 페이지
    path: '/library/:libCode',
    name: 'LibraryDetail',
    component: LibraryDetail,
    props: true, // URL 파라미터를 컴포넌트 내 props로 전달
  },
  {
    // ISBN을 파라미터로 받는 도서 상세 페이지
    path: '/book/:isbn',
    name: 'BookDetail',
    component: BookDetail,
    props: true,
  },

  {
    path: '/library/:name',
    name: 'LibraryDetail',
    component: () => import('../views/LibraryDetail.vue'),
    props: true,
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

export default router;
