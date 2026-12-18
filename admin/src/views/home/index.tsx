import { computed, defineComponent, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue';
import { useRouter } from 'vue-router';
import { ElButton, ElEmpty, ElSkeleton } from 'element-plus';
import { Card } from '@/components/base/Card';
import { getV1AdminDashboardTodos as getTodos } from '@/api';

import { usePermission } from '@/hooks/usePermission';
import { useAuthStore } from '@/stores/modules/auth';

import { getDrawerLocation } from '@/routers';
import './index.scss';
import type { IGetV1AdminDashboardTodosRes } from '@/api';

import { createLatestRequest } from '@/utils/request';

type TodoItem = IGetV1AdminDashboardTodosRes['items'][number];

export default defineComponent({
	name: 'ManagementHome',
	setup() {
		const router = useRouter();
		const auth = useAuthStore();
		const canRead = usePermission('dashboard:todos:read');
		const items = shallowRef<TodoItem[]>([]);
		const loading = ref(false);
		const latest = createLatestRequest();
		const links = computed(() =>
			auth.flatMenuListGet
				.filter((item) => item.path && item.path !== '/home' && item.meta?.hidden === 0 && !item.children?.length)
				.slice(0, 12)
		);
		async function load() {
			const request = latest.begin();
			items.value = [];
			loading.value = false;
			if (!canRead.value) return;
			loading.value = true;
			try {
				const result = await getTodos();
				if (latest.isCurrent(request)) items.value = result.items;
			} catch (cause) {
				// 接口失败由统一请求层提示。
			} finally {
				if (latest.isCurrent(request)) loading.value = false;
			}
		}
		onMounted(load);
		watch(canRead, load);
		onBeforeUnmount(() => latest.invalidate());
		return () => (
			<section class="management-page">
				<div class="management-actions management-page-actions">
					{canRead.value && (
						<ElButton disabled={loading.value} onClick={load}>
							刷新待办
						</ElButton>
					)}
				</div>
				{canRead.value ? (
					loading.value ? (
						<Card>
							<ElSkeleton rows={5} animated />
						</Card>
					) : items.value.length ? (
						<div class="home-todos">
							{items.value.map((item) => (
								<button
									class="home-todo"
									type="button"
									key={item.key}
									onClick={() => router.push(getDrawerLocation(item.path, item.query) || { path: item.path, query: item.query })}
								>
									<span>{item.title}</span>
									<strong>{item.count}</strong>
									<span>查看并处理 →</span>
								</button>
							))}
						</div>
					) : (
						<Card>
							<ElEmpty description="暂无获授权的待办指标" />
						</Card>
					)
				) : (
					<Card>
						<h2 class="management-section-title">欢迎使用寝口袋经营后台</h2>
					</Card>
				)}
				<Card>
					<h2 class="management-section-title">已授权页面</h2>
					<div class="home-links">
						{links.value.map((item) => (
							<ElButton key={item.path} onClick={() => router.push(item.path)}>
								{item.name}
							</ElButton>
						))}
					</div>
					{links.value.length === 0 && <p class="management-muted">暂无可用页面，请联系管理员配置访问权限。</p>}
				</Card>
			</section>
		);
	}
});
