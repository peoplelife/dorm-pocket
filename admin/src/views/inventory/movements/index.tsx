import { tableConfig } from './table-schema';
import { searchSchema } from './search-schema';
import { defineComponent } from 'vue';
import { useRoute } from 'vue-router';
import { BaseTable } from '@/components/base';
import { usePermission } from '@/hooks/usePermission';

export default defineComponent({
	name: 'ManagementStockMovements',
	setup() {
		const route = useRoute();
		const canRead = usePermission('inventory:movement:read');
		const initialVariantId = String(route.query.variantId || '');
		return () => (
			<section class="management-page">
				<BaseTable
					rowKey="id"
					tableTitle="库存流水列表"
					tableActions={[]}
					searchSchema={searchSchema(initialVariantId)}
					showSearch={canRead.value}
					showPagination={canRead.value}
					searchText="查询"
					tableConfig={() => tableConfig(canRead.value)}
				/>
			</section>
		);
	}
});
