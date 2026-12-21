import { ElInput } from 'element-plus';
// 直接引入具体组件，避免通过 base/index.ts 形成循环依赖
import { BaseSelect } from './Select';
import { IconSelect } from './IconSelect';
import { Radio } from './Radio';
import { TreeSelect } from './TreeSelect';
import { UpLoad } from './UpLoad';
import { Slider } from './Slider';
import { DatePicker } from './DatePicker';
import { InputNumber } from './InputNumber';
import { Switch } from './Switch';
import { Checkbox } from './Checkbox';

export const BASE_COMPONENTS = {
	input: ElInput,
	date: DatePicker,
	switch: Switch,
	checkbox: Checkbox,
	number: InputNumber,
	select: BaseSelect,
	iconselect: IconSelect,
	upload: UpLoad,
	treeSelect: TreeSelect,
	radio: Radio,
	inputNumber: InputNumber,
	slider: Slider
};
