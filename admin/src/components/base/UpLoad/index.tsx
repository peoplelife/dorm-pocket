import { postV1Files as uploadFileRequest } from '@/api';
import { Plus } from '@element-plus/icons-vue';
import { ElUpload, ElIcon, ElMessage, type UploadFile } from 'element-plus';
import { defineComponent, toRefs } from 'vue';
import { imageValidationError, isPublicImageUrl, publicImageUrl } from '@/utils/image';
import { recoverAuthorization } from '@/utils/authorization';

export const UpLoad = defineComponent({
	props: {
		modelValue: {
			type: String,
			default: ''
		},
		limit: {
			type: Number,
			default: 1
		},
		disabled: Boolean,
		accept: {
			type: String,
			default: 'image/png,image/jpeg,image/webp'
		}
	},
	emits: ['update:modelValue', 'uploading'],
	setup(props, { emit, attrs }) {
		const { modelValue, limit } = toRefs(props);
		const fileList = ref<UploadFile[]>([]);
		const uploadFile = async (options) => {
			const { file, onError, onSuccess } = options;
			if (props.disabled) return;
			emit('uploading', true);
			try {
				const data = new FormData();
				data.append('file', file);
				data.append('path', 'uploads');
				const res = await uploadFileRequest(undefined, { data });
				if (!res.url || !isPublicImageUrl(res.url)) throw new Error('上传未返回有效图片地址');
				const uploadFile: UploadFile = {
					name: res.originalName,
					url: res.url,
					status: 'success',
					uid: Date.now()
				};
				onSuccess(uploadFile);
				ElMessage.success('上传成功');
			} catch (error) {
				await recoverAuthorization(error);
				onError(error);
			} finally {
				emit('uploading', false);
			}
		};

		const handleSuccess = (response) => {
			const url = response.url;
			emit('update:modelValue', url);
		};
		watch(
			() => modelValue.value,
			(newValue) => {
				if (newValue) {
					fileList.value = [
						{
							name: newValue.split('/').pop() ?? 'image',
							url: publicImageUrl(newValue),
							status: 'success',
							uid: Date.now()
						}
					];
				} else {
					fileList.value = [];
				}
			},
			{ immediate: true }
		);
		return () => (
			<ElUpload
				{...attrs}
				listType="picture-card"
				v-model:file-list={fileList.value}
				httpRequest={uploadFile}
				onSuccess={handleSuccess}
				limit={limit.value}
				disabled={props.disabled}
				accept={props.accept}
				beforeUpload={(file) => {
					const error = imageValidationError(file);
					if (error) ElMessage.error(error);
					return !error;
				}}
				onRemove={() => emit('update:modelValue', '')}
			>
				<ElIcon>
					<Plus />
				</ElIcon>
			</ElUpload>
		);
	}
});
