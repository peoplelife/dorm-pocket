package com.dormpocket.modules.order.service;

import com.dormpocket.common.web.*;
import com.dormpocket.modules.order.dto.OrderDtos.*;
import com.dormpocket.modules.order.mapper.OrderMapper;
import com.dormpocket.modules.order.mapper.OrderMapper.Stored;
import com.dormpocket.modules.groupbuy.service.GroupService;
import com.dormpocket.modules.store.mapper.StoreMapper;
import com.dormpocket.modules.store.service.StoreService;
import com.dormpocket.modules.user.mapper.AddressMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class OrderService {
    private final OrderMapper mapper;
    private final AddressMapper addresses;
    private final GroupService groups;
    private final StoreService store;
    private final StoreMapper settings;
    private final ObjectMapper json;
    private final int etaMin;
    private final int etaMax;
    private final int paymentMinutes;

    public OrderService(OrderMapper mapper, AddressMapper addresses, GroupService groups, StoreService store,
                        StoreMapper settings, ObjectMapper json,
                        @Value("${dormpocket.delivery.eta-minutes-min:15}") int etaMin,
                        @Value("${dormpocket.delivery.eta-minutes-max:25}") int etaMax,
                        @Value("${dormpocket.payment.timeout-minutes:15}") int paymentMinutes) {
        this.mapper=mapper; this.addresses=addresses; this.groups=groups; this.store=store;
        this.settings=settings; this.json=json;
        if (etaMin < 1 || etaMax < etaMin || paymentMinutes < 1) throw new IllegalArgumentException("Invalid order timing configuration");
        this.etaMin=etaMin; this.etaMax=etaMax; this.paymentMinutes=paymentMinutes;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Preview preview(long userId, CheckoutInput request) {
        var quote = calculate(userId, request, false);
        var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var etaStart=now.plusSeconds(etaMin * 60L);
        var etaEnd=now.plusSeconds(etaMax * 60L);
        return new Preview(request.mode(), request.groupBuyId(), quote.lines, quote.address, quote.money,
                quote.threshold, Math.max(0, quote.threshold - quote.money.itemsAmountCents()), etaStart, etaEnd, List.of(), now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Created create(long userId, CheckoutInput request, String key) {
        String normalizedKey=key(key);
        if (mapper.lockUser(userId) == null) throw new ApiException(HttpStatus.UNAUTHORIZED,"AUTH_REQUIRED","请重新登录");
        var old=mapper.byKey(userId, normalizedKey);
        String requestHash = requestHash(userId, request);
        if (old != null) {
            if (!old.requestHash().equals(requestHash)) throw conflict("IDEMPOTENCY_CONFLICT","同一个幂等键不能用于不同请求");
            return new Created(view(userId, old),false);
        }
        mapper.lockStore();
        var quote=calculate(userId,request,true);
        var now=Instant.now();
        if (quote.groupExpires != null && !now.isBefore(quote.groupExpires)) throw conflict("GROUP_EXPIRED","拼单已过期");
        var entry=new OrderMapper.NewOrder();
        entry.orderNo=UUID.randomUUID().toString().replace("-","");
        entry.groupId=request.mode()==Mode.group?Ids.parse(request.groupBuyId()):null;
        entry.userId=userId;
        entry.subtotal=quote.money.itemsAmountCents(); entry.shipping=quote.money.deliveryFeeCents();
        entry.threshold=quote.threshold; entry.total=quote.money.totalCents(); entry.address=new String(bytes(quote.address), StandardCharsets.UTF_8);
        entry.note=request.customerNote(); entry.key=normalizedKey; entry.digest=requestHash;
        entry.etaStart=now.plusSeconds(etaMin * 60L);
        entry.etaEnd=now.plusSeconds(etaMax * 60L);
        entry.expires=now.plusSeconds(paymentMinutes * 60L);
        mapper.insert(entry);
        for (var line:quote.lines) mapper.insertLine(entry.id,line);
        for (var item:quantities(quote.lines).entrySet()) {
            if(mapper.reserve(item.getKey(),item.getValue())!=1) throw conflict("OUT_OF_STOCK","商品库存不足");
            mapper.movement(item.getKey(),entry.id,"reserve",item.getValue(),"待支付订单占库",userId);
        }
        if(entry.groupId!=null) groups.markLocked(entry.groupId);
        return new Created(view(userId,mapper.find(entry.id)),true);
    }

    public Order get(long userId,long id) { return view(userId,require(mapper.find(id))); }

    public Order byKey(long userId,String key) { return view(userId,require(mapper.byKey(userId,key(key)))); }

    public PageResponse<Summary> list(long userId,int page,int size,String tab) {
        if (!Set.of("all","pending_payment","in_progress","completed","after_sales").contains(tab)) throw invalid("订单筛选值无效");
        var list=mapper.list(userId,tab,size,(page-1L)*size).stream().map(row->summary(view(userId,row))).toList();
        return new PageResponse<>(list,page,size,mapper.count(userId,tab));
    }

    public PageResponse<Summary> adminList(String orderNo,String orderStatus,String paymentStatus,String deliveryStatus,int page,int size) {
        validateState(orderStatus,Set.of("pending_payment","paid","preparing","completed","cancelled"));
        validateState(paymentStatus,Set.of("unpaid","paid","partially_refunded","refunded"));
        validateState(deliveryStatus,Set.of("pending","preparing","delivering","delivered","cancelled"));
        // shortcut: no delivery tasks in this release; join delivery_tasks when fulfillment is enabled.
        if(deliveryStatus!=null) return new PageResponse<>(List.of(),page,size,0);
        var list=mapper.adminList(orderNo,orderStatus,paymentStatus,size,(page-1L)*size)
                .stream().map(row->summary(view(row.buyerUserId(),row))).toList();
        return new PageResponse<>(list,page,size,mapper.adminCount(orderNo,orderStatus,paymentStatus));
    }

    private void validateState(String state,Set<String> allowed) {
        if(state!=null && !allowed.contains(state)) throw invalid("订单筛选状态无效");
    }

    private Summary summary(Order order) {
        var previews=order.items().stream().limit(3).map(line->new ItemPreview(line.productName(),line.specName(),line.quantity(),mapper.cover(Ids.parse(line.skuId())))).toList();
        return new Summary(order.id(),order.orderNo(),order.groupBuyId(),order.orderStatus(),order.paymentStatus(),
                order.deliveryStatus(),order.refundStatus(),order.items().stream().mapToInt(Line::quantity).sum(),previews,
                order.money(),order.createdAt(),order.allowedActions());
    }

    public AdminOrder adminGet(long id) { return adminView(require(mapper.find(id))); }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminOrder adminCancel(long operatorId,long id,String reason) {
        return adminView(cancelUnpaid(require(mapper.find(id)),operatorId,reason));
    }

    private AdminOrder adminView(Stored row) {
        return new AdminOrder(view(row.buyerUserId(),row),row.customerNote(),row.cancelReason(),row.cancelledAt(),
                row.cancelledByUserId()==null?null:row.cancelledByUserId().toString());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Order cancel(long userId,long id,String reason) {
        var before=require(mapper.find(id));
        view(userId,before);
        if(before.buyerUserId()!=userId) throw new ApiException(HttpStatus.FORBIDDEN,"FORBIDDEN","仅付款人可取消订单");
        return view(userId,cancelUnpaid(before,userId,reason));
    }

    private Stored cancelUnpaid(Stored before,long actorId,String reason) {
        if(before.groupBuyId()!=null) mapper.lockGroup(before.groupBuyId());
        var row=require(mapper.lock(before.id()));
        if (row.status().equals("cancelled")) return row;
        if (!row.status().equals("pending_payment") || !row.paymentStatus().equals("unpaid")) throw conflict("ORDER_STATE_CONFLICT","订单不能直接取消，请通过售后处理");
        release(row,actorId,reason,false);
        return require(mapper.find(before.id()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void expire(long id) {
        var before=mapper.find(id);
        if(before==null) return;
        if(before.groupBuyId()!=null) mapper.lockGroup(before.groupBuyId());
        var row=mapper.lock(id);
        if(row.status().equals("pending_payment") && !Instant.now().isBefore(row.paymentExpiresAt())) release(row,null,"支付超时自动关闭",true);
    }

    private void release(Stored row,Long userId,String reason,boolean timeout) {
        var counts=quantities(mapper.lines(row.id()));
        for(var entry:counts.entrySet()) {
            mapper.lockSku(entry.getKey());
            if(mapper.release(entry.getKey(),entry.getValue())!=1) throw new IllegalStateException("Reserved inventory invariant broken");
            mapper.movement(entry.getKey(),row.id(),"release",-entry.getValue(),"未支付订单释放库存",userId);
        }
        mapper.cancel(row.id(),userId,reason);
        if(row.groupBuyId()!=null) mapper.closeGroup(row.groupBuyId(),timeout?"failed":"cancelled",reason,userId);
    }

    private Quote calculate(long userId,CheckoutInput request,boolean locking) {
        DeliveryAddress address;
        Instant groupExpires=null;
        List<Line> lines=new ArrayList<>();
        if(request.mode()==Mode.direct) {
            var a=addresses.find(userId,Ids.parse(request.addressId()));
            if(a==null) throw notFound();
            address=new DeliveryAddress(Long.toString(a.serviceLocationId()),a.buildingName(),a.deliveryPoint(),a.room(),a.contactName(),a.contactPhone());
            for(var entry:requestedItems(request.items()).entrySet()) lines.add(price(entry.getKey(),userId,entry.getValue(),false,locking));
        } else {
            var group=groups.checkout(userId,Ids.parse(request.groupBuyId()),locking);
            var a=group.address();
            address=new DeliveryAddress(a.serviceLocationId(),a.buildingName(),a.deliveryPoint(),a.room(),a.contactName(),a.contactPhone());
            groupExpires=group.expiresAt();
            var sorted=group.items().stream().sorted(Comparator.comparingLong(item->Ids.parse(item.skuId()))).toList();
            for(var item:sorted) lines.add(price(Ids.parse(item.skuId()),Ids.parse(item.selectedByUserId()),item.quantity(),true,locking));
        }
        var info=store.info(Ids.parse(address.serviceLocationId()));
        if(!info.isOpen()) throw conflict("STORE_CLOSED","当前不在营业时间");
        var rules=settings.settings();
        if(rules.maxActiveOrders()!=null && mapper.activeCount()>=rules.maxActiveOrders()) throw conflict("CAPACITY_EXCEEDED","当前配送容量已满");
        var counts=quantities(lines);
        for(var item:counts.entrySet()) {
            var sku=mapper.sku(item.getKey());
            if(sku.stockOnHand()-sku.stockReserved()<item.getValue()) throw conflict("OUT_OF_STOCK","商品库存不足");
        }
        int amount=checked(lines.stream().mapToLong(Line::lineAmountCents).sum());
        int fee=amount>=rules.freeDeliveryThresholdCents()?0:rules.deliveryFeeCents();
        int total=checked((long)amount+fee);
        if(total==0) throw conflict("ZERO_TOTAL_UNSUPPORTED","首期不支持零元订单");
        return new Quote(address,List.copyOf(lines),new Money(amount,0,fee,total),rules.freeDeliveryThresholdCents(),groupExpires);
    }

    private Line price(long skuId,long userId,int quantity,boolean group,boolean locking) {
        if(locking) mapper.lockSku(skuId);
        var sku=mapper.sku(skuId);
        if(sku==null || !sku.categoryActive() || !sku.skuStatus().equals("active") || !sku.productStatus().equals("active")) throw conflict("PRODUCT_UNAVAILABLE","商品不可售");
        int price=group && sku.groupPriceCents()!=null?sku.groupPriceCents():sku.priceCents();
        return new Line(null,Long.toString(skuId),Long.toString(userId),sku.name(),sku.specName(),quantity,price,checked((long)price*quantity));
    }

    private Order view(long userId,Stored row) {
        var lines=mapper.lines(row.id());
        boolean buyer=row.buyerUserId()==userId;
        if(!buyer && lines.stream().noneMatch(line->line.selectedByUserId().equals(Long.toString(userId)))) throw notFound();
        DeliveryAddress address;
        try { address=json.readValue(row.addressJson(),DeliveryAddress.class); }
        catch(JsonProcessingException error) { throw new IllegalStateException(error); }
        if(!buyer) address=new DeliveryAddress(address.serviceLocationId(),address.buildingName(),address.deliveryPoint(),null,null,null);
        var actions=buyer && row.status().equals("pending_payment") && Instant.now().isBefore(row.paymentExpiresAt())?List.of("cancel"):List.<String>of();
        return new Order(Long.toString(row.id()),row.orderNo(),row.groupBuyId()==null?null:row.groupBuyId().toString(),Long.toString(row.buyerUserId()),
                row.status(),row.paymentStatus(),null,"none",lines,new Money(row.itemsAmountCents(),row.discountCents(),row.deliveryFeeCents(),row.totalCents()),
                address,row.deliveryEtaStart(),row.deliveryEtaEnd(),row.paymentExpiresAt(),row.paidAt(),row.createdAt(),Instant.now(),actions);
    }

    private TreeMap<Long,Integer> quantities(List<Line> lines) {
        var result=new TreeMap<Long,Integer>();
        for(var line:lines) result.merge(Ids.parse(line.skuId()),line.quantity(),Math::addExact);
        return result;
    }

    private TreeMap<Long,Integer> requestedItems(List<CartItem> items) {
        var result=new TreeMap<Long,Integer>();
        for(var item:items) {
            int count=result.merge(Ids.parse(item.skuId()),item.quantity(),Integer::sum);
            if(count>999) throw invalid("单项数量超过上限");
        }
        return result;
    }

    private String requestHash(long userId, CheckoutInput request) {
        var items = request.items() == null ? null : requestedItems(request.items());
        var content = Arrays.asList(userId, request.mode(), request.groupBuyId(), request.addressId(), items, request.customerNote());
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes(content)));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 unavailable", error);
        }
    }
    private byte[] bytes(Object value) {
        try { return json.writeValueAsBytes(value); }
        catch(JsonProcessingException error) { throw new IllegalStateException(error); }
    }
    private int checked(long amount) {
        if(amount<0 || amount>Integer.MAX_VALUE) throw invalid("金额超过允许范围");
        return (int)amount;
    }
    private String key(String key) {
        try {
            var uuid=UUID.fromString(key);
            if(!uuid.toString().equalsIgnoreCase(key)) throw new IllegalArgumentException();
            return uuid.toString();
        } catch(RuntimeException error) {
            throw new ApiException(HttpStatus.BAD_REQUEST,"IDEMPOTENCY_KEY_REQUIRED","需要标准 UUID 格式的 Idempotency-Key");
        }
    }
    private Stored require(Stored value) { if(value==null) throw notFound(); return value; }
    private ApiException notFound() { return new ApiException(HttpStatus.NOT_FOUND,"RESOURCE_NOT_FOUND","订单或地址不存在"); }
    private ApiException invalid(String text) { return new ApiException(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR",text); }
    private ApiException conflict(String code,String text) { return new ApiException(HttpStatus.CONFLICT,code,text); }
    private record Quote(DeliveryAddress address,List<Line> lines,Money money,int threshold,Instant groupExpires) {}
    public record Created(Order order,boolean created) {}
}
